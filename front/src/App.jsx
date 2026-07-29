import {
  useCallback,
  useEffect,
  useMemo,
  useReducer,
  useRef,
  useState,
} from "react";
import {
  Info,
  SpinnerGap,
} from "@phosphor-icons/react";
import { getHealth, getModules, getRecords } from "./api.js";
import { ChatWorkspace } from "./components/ChatWorkspace.jsx";
import { SearchComposer } from "./components/SearchComposer.jsx";

const DEFAULT_MAX_ROWS = 200;
let rowSequence = 1;

function createRow(query = "") {
  return {
    key: `row-${rowSequence++}`,
    query,
    selected: null,
    record: null,
    error: "",
    status: "idle",
    revision: 0,
  };
}

function rowsReducer(state, action) {
  switch (action.type) {
    case "reset":
      return [createRow()];
    case "add":
      return state.length >= action.maxRows ? state : [...state, createRow()];
    case "remove": {
      const next = state.filter((row) => row.key !== action.rowKey);
      return next.length ? next : [createRow()];
    }
    case "update":
      return state.map((row) => {
        if (row.key !== action.rowKey) return row;
        const queryChanged =
          Object.prototype.hasOwnProperty.call(action.patch, "query") &&
          action.patch.query !== row.query;
        return {
          ...row,
          ...action.patch,
          status: queryChanged ? "idle" : (action.patch.status ?? row.status),
          revision: queryChanged ? row.revision + 1 : row.revision,
        };
      });
    case "appendQueries": {
      const queries = action.queries.slice(0, action.maxRows);
      const next = [...state];
      let queryIndex = 0;

      for (let index = 0; index < next.length && queryIndex < queries.length; index += 1) {
        if (!next[index].query.trim()) {
          next[index] = createRow(queries[queryIndex++]);
        }
      }
      while (queryIndex < queries.length && next.length < action.maxRows) {
        next.push(createRow(queries[queryIndex++]));
      }
      return next;
    }
    case "queryStart": {
      const keys = new Set(action.snapshots.map((snapshot) => snapshot.key));
      return state.map((row) =>
        keys.has(row.key)
          ? { ...row, error: "", status: "querying" }
          : row,
      );
    }
    case "querySuccess": {
      const snapshots = new Map(
        action.snapshots.map((snapshot) => [snapshot.key, snapshot]),
      );
      return state.map((row) => {
        const snapshot = snapshots.get(row.key);
        if (
          !snapshot ||
          row.revision !== snapshot.revision ||
          row.query.trim() !== snapshot.query
        ) {
          return row;
        }

        const record = action.recordsByCode.get(snapshot.code);
        if (!record) {
          return {
            ...row,
            record: null,
            error: "未查到该物料编码",
            status: "not-found",
          };
        }

        const code = String(record.fields?.FNumber ?? snapshot.code);
        return {
          ...row,
          query: code,
          selected: {
            id: record.id,
            code,
            name: String(record.fields?.FName ?? ""),
          },
          record,
          error: "",
          status: "success",
        };
      });
    }
    case "queryError": {
      const snapshots = new Map(
        action.snapshots.map((snapshot) => [snapshot.key, snapshot]),
      );
      return state.map((row) => {
        const snapshot = snapshots.get(row.key);
        if (
          !snapshot ||
          row.revision !== snapshot.revision ||
          row.query.trim() !== snapshot.query
        ) {
          return row;
        }
        return { ...row, error: action.message, status: "error" };
      });
    }
    default:
      return state;
  }
}

function describeQueryError(error) {
  switch (error?.code) {
    case "REQUEST_TIMEOUT":
      return "金蝶响应超时，请稍后重试；已输入的物料不会丢失。";
    case "NETWORK_ERROR":
      return "无法连接后端查询服务，请确认后端程序已启动。";
    case "KINGDEE_AUTH_ERROR":
    case "AUTH_ERROR":
      return "金蝶接口认证失败，请联系管理员检查接口配置。";
    case "KINGDEE_BUSY":
    case "SERVICE_BUSY":
      return "当前查询较多，请稍后重试。";
    default:
      return error?.message || "查询失败，请稍后重试。";
  }
}

export function App() {
  const [activeView, setActiveView] = useState("chat");
  const [modules, setModules] = useState([]);
  const [activeModuleKey, setActiveModuleKey] = useState("");
  const [rows, dispatchRows] = useReducer(rowsReducer, undefined, () => [
    createRow(),
  ]);
  const [modulesLoading, setModulesLoading] = useState(true);
  const [queryState, setQueryState] = useState({ loading: false, rowKey: "" });
  const [pageError, setPageError] = useState("");
  const [connection, setConnection] = useState({ label: "连接中", error: false });
  const rowsRef = useRef(rows);
  const activeModuleRef = useRef(null);
  const requestRef = useRef({ id: 0, controller: null });

  rowsRef.current = rows;

  useEffect(() => {
    const controller = new AbortController();

    Promise.allSettled([
      getModules(controller.signal),
      getHealth(controller.signal),
    ]).then(([modulesResult, healthResult]) => {
      if (controller.signal.aborted) return;

      if (modulesResult.status === "fulfilled") {
        setModules(modulesResult.value);
        setActiveModuleKey(modulesResult.value[0]?.key ?? "");
      } else {
        setPageError(describeQueryError(modulesResult.reason));
      }

      if (
        healthResult.status === "fulfilled" &&
        healthResult.value?.status === "UP"
      ) {
        setConnection({ label: "金蝶连接正常", error: false });
      } else {
        setConnection({ label: "金蝶连接异常", error: true });
      }
      setModulesLoading(false);
    });

    return () => controller.abort();
  }, []);

  const activeModule = useMemo(
    () => modules.find((module) => module.key === activeModuleKey) ?? null,
    [activeModuleKey, modules],
  );
  activeModuleRef.current = activeModule;

  const maxRows = activeModule?.maxBatchSize ?? DEFAULT_MAX_ROWS;
  const inputRowCount = useMemo(
    () => rows.filter((row) => row.query.trim()).length,
    [rows],
  );
  const filledRowCount = useMemo(
    () => rows.filter((row) => row.record).length,
    [rows],
  );

  const cancelActiveQuery = useCallback(() => {
    requestRef.current.controller?.abort();
    requestRef.current.controller = null;
  }, []);

  useEffect(() => cancelActiveQuery, [cancelActiveQuery]);

  const changeModule = useCallback(
    (moduleKey) => {
      if (moduleKey === activeModuleRef.current?.key) return;
      cancelActiveQuery();
      setActiveModuleKey(moduleKey);
      dispatchRows({ type: "reset" });
      setQueryState({ loading: false, rowKey: "" });
      setPageError("");
    },
    [cancelActiveQuery],
  );

  const updateRow = useCallback((rowKey, patch) => {
    dispatchRows({ type: "update", rowKey, patch });
  }, []);

  const addRow = useCallback(() => {
    dispatchRows({ type: "add", maxRows: activeModuleRef.current?.maxBatchSize ?? DEFAULT_MAX_ROWS });
  }, []);

  const addBatchRows = useCallback((queries) => {
    dispatchRows({
      type: "appendQueries",
      queries,
      maxRows: activeModuleRef.current?.maxBatchSize ?? DEFAULT_MAX_ROWS,
    });
    setPageError("");
  }, []);

  const removeRow = useCallback((rowKey) => {
    dispatchRows({ type: "remove", rowKey });
  }, []);

  const clearRows = useCallback(() => {
    cancelActiveQuery();
    dispatchRows({ type: "reset" });
    setQueryState({ loading: false, rowKey: "" });
    setPageError("");
  }, [cancelActiveQuery]);

  const confirmQuery = useCallback(
    async (targetRowKey = "") => {
      const rowKey = typeof targetRowKey === "string" ? targetRowKey : "";
      const module = activeModuleRef.current;
      const currentRows = rowsRef.current;
      const candidateRows = rowKey
        ? currentRows.filter((row) => row.key === rowKey)
        : currentRows;
      const filledRows = candidateRows.filter((row) => row.query.trim());

      if (!filledRows.length || !module) {
        const message = "请先输入完整物料编码，或输入关键词后从下拉框选择物料。";
        if (rowKey) {
          dispatchRows({
            type: "update",
            rowKey,
            patch: { error: message, status: "error" },
          });
        }
        setPageError(message);
        return;
      }

      cancelActiveQuery();
      const controller = new AbortController();
      const requestId = requestRef.current.id + 1;
      requestRef.current = { id: requestId, controller };

      const snapshots = filledRows.map((row) => ({
        key: row.key,
        query: row.query.trim(),
        revision: row.revision,
        code: row.selected?.code ?? row.query.trim(),
      }));
      const codes = Array.from(
        new Set(snapshots.map((snapshot) => snapshot.code).filter(Boolean)),
      ).slice(0, module.maxBatchSize ?? DEFAULT_MAX_ROWS);

      dispatchRows({ type: "queryStart", snapshots });
      setPageError("");
      setQueryState({ loading: true, rowKey });

      try {
        const data = await getRecords(module.key, codes, controller.signal);
        if (requestRef.current.id !== requestId) return;

        const recordsByCode = new Map(
          data
            .map((record) => [String(record.fields?.FNumber ?? ""), record])
            .filter(([code]) => code),
        );
        dispatchRows({ type: "querySuccess", snapshots, recordsByCode });

        const missingCount = codes.filter((code) => !recordsByCode.has(code)).length;
        if (missingCount) {
          setPageError(
            `${missingCount} 个物料编码未查到；其余物料已正常填充，请检查标红行。`,
          );
        }
      } catch (error) {
        if (error?.code === "REQUEST_ABORTED") return;
        if (requestRef.current.id !== requestId) return;
        const message = describeQueryError(error);
        dispatchRows({ type: "queryError", snapshots, message });
        setPageError(message);
      } finally {
        if (requestRef.current.id === requestId) {
          requestRef.current.controller = null;
          setQueryState({ loading: false, rowKey: "" });
        }
      }
    },
    [cancelActiveQuery],
  );

  return (
    <div className="app-shell">
      <header className="experience-header">
        <nav className="experience-tabs" aria-label="查询方式">
          <button
            type="button"
            className={activeView === "chat" ? "active" : ""}
            onClick={() => setActiveView("chat")}
          >
            智能查询
          </button>
          <button
            type="button"
            className={activeView === "advanced" ? "active" : ""}
            onClick={() => setActiveView("advanced")}
          >
            高级查询
          </button>
        </nav>
      </header>

      <div hidden={activeView !== "chat"}>
        <ChatWorkspace />
      </div>

      {activeView === "advanced" ? (
        modulesLoading ? (
          <main className="boot-state embedded">
            <SpinnerGap size={28} className="spin" aria-hidden="true" />
            <span>正在连接查询服务…</span>
          </main>
        ) : (
          <>
          <nav className="module-tabs" aria-label="数据模块">
            {modules.map((module) => (
              <button
                type="button"
                className={module.key === activeModuleKey ? "active" : ""}
                onClick={() => changeModule(module.key)}
                key={module.key}
              >
                {module.label}
              </button>
            ))}
          </nav>

          <main className="workspace">
            <section className="query-section" aria-labelledby="query-title">
              <div className="section-heading">
                <div>
                  <h1 id="query-title">物料信息查询</h1>
                  <p>
                    输入完整物料编码可直接查询；输入编码或名称片段时，请从金蝶物料档案的模糊推荐中选择。
                  </p>
                </div>
              </div>

              {activeModule ? (
                <SearchComposer
                  module={activeModule}
                  rows={rows}
                  maxRows={maxRows}
                  onRowChange={updateRow}
                  onAddRow={addRow}
                  onBatchAdd={addBatchRows}
                  onRemoveRow={removeRow}
                  onClear={clearRows}
                  onConfirm={confirmQuery}
                  onQueryRow={confirmQuery}
                  loading={queryState.loading}
                  queryingRowKey={queryState.rowKey}
                />
              ) : null}

              <div className="query-note" role={pageError ? "alert" : "status"}>
                <Info size={18} weight="fill" aria-hidden="true" />
                <strong>
                  当前输入 {inputRowCount}/{maxRows} 个物料
                  {filledRowCount ? ` / 已填充 ${filledRowCount} 行` : ""}
                </strong>
                <span className="note-divider" aria-hidden="true" />
                <span className={pageError ? "error-text" : ""}>
                  {pageError || "查询结果会直接写入当前表格对应行。"}
                </span>
                {queryState.loading ? (
                  <span className="query-progress">
                    <SpinnerGap size={18} className="spin" aria-hidden="true" />
                    查询中，请稍候…
                  </span>
                ) : (
                  <span className={`connection-state ${connection.error ? "error" : ""}`}>
                    <span aria-hidden="true" />
                    {connection.label}
                  </span>
                )}
              </div>
            </section>
          </main>
          </>
        )
      ) : null}
    </div>
  );
}
