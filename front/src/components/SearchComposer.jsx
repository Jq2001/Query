import { useCallback, useMemo, useState } from "react";
import {
  Broom,
  Check,
  ClipboardText,
  Plus,
  SpinnerGap,
  X,
} from "@phosphor-icons/react";
import { SearchRow } from "./SearchRow.jsx";

function parseBatchInput(value) {
  return value
    .split(/[\r\n\t,，;；]+/)
    .map((item) => item.trim())
    .filter(Boolean);
}

export function SearchComposer({
  module,
  rows,
  maxRows,
  onRowChange,
  onAddRow,
  onBatchAdd,
  onRemoveRow,
  onClear,
  onConfirm,
  onQueryRow,
  loading,
  queryingRowKey,
}) {
  const [batchOpen, setBatchOpen] = useState(false);
  const [batchText, setBatchText] = useState("");
  const [batchError, setBatchError] = useState("");
  const [activeSuggestionRowKey, setActiveSuggestionRowKey] = useState("");
  const tableFields = useMemo(
    () => module.fields.filter((field) => field.table && field.key !== "FNumber"),
    [module.fields],
  );
  const remainingRows = Math.max(0, maxRows - rows.length);
  const inputCount = useMemo(
    () => rows.filter((row) => row.query.trim()).length,
    [rows],
  );

  const openSuggestionsForRow = useCallback((rowKey) => {
    setActiveSuggestionRowKey(rowKey);
  }, []);

  const closeSuggestionsForRow = useCallback((rowKey) => {
    setActiveSuggestionRowKey((current) => (current === rowKey ? "" : current));
  }, []);

  function submitBatch() {
    const items = parseBatchInput(batchText);
    if (!items.length) {
      setBatchError("请先粘贴物料编码");
      return;
    }

    const blankRows = rows.filter((row) => !row.query.trim()).length;
    const capacity = remainingRows + blankRows;
    if (items.length > capacity) {
      setBatchError(`当前最多还能导入 ${capacity} 个物料，请分批处理。`);
      return;
    }

    onBatchAdd(items);
    setBatchText("");
    setBatchError("");
    setBatchOpen(false);
  }

  return (
    <div className="material-table-panel">
      <div className="table-toolbar">
        <span>已输入 {inputCount} 条，单次最多 {maxRows} 条</span>
        <button
          type="button"
          className="batch-toggle-button"
          onClick={() => {
            setBatchOpen((current) => !current);
            setBatchError("");
          }}
          disabled={rows.length >= maxRows && !rows.some((row) => !row.query.trim())}
        >
          <ClipboardText size={17} aria-hidden="true" />
          批量粘贴
        </button>
      </div>

      {batchOpen ? (
        <div className="batch-panel">
          <div className="batch-panel-heading">
            <div>
              <strong>批量录入物料编码</strong>
              <span>支持从 Excel 复制一列，也支持换行、逗号或分号分隔。</span>
            </div>
            <button
              type="button"
              className="batch-close-button"
              onClick={() => setBatchOpen(false)}
              aria-label="关闭批量粘贴"
            >
              <X size={18} aria-hidden="true" />
            </button>
          </div>
          <textarea
            value={batchText}
            onChange={(event) => {
              setBatchText(event.target.value);
              setBatchError("");
            }}
            placeholder={"例如：\n100101010100001\n100101010100002"}
            autoFocus
          />
          <div className="batch-panel-footer">
            <span className={batchError ? "error-text" : ""}>
              {batchError || `当前可再录入 ${remainingRows + rows.filter((row) => !row.query.trim()).length} 条`}
            </span>
            <button type="button" className="batch-apply-button" onClick={submitBatch}>
              填入表格
            </button>
          </div>
        </div>
      ) : null}

      <div className="material-table-scroll">
        <table className="material-entry-table">
          <thead>
            <tr>
              <th>行号</th>
              <th>
                {module.searchLabel}
                <em>*</em>
              </th>
              {tableFields.map((field) => (
                <th key={field.key} title={field.key}>
                  {field.label}
                </th>
              ))}
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row, index) => (
              <SearchRow
                key={row.key}
                module={module}
                fields={tableFields}
                row={row}
                index={index}
                canRemove={rows.length > 1}
                isLast={index === rows.length - 1}
                canAdd={rows.length < maxRows}
                activeSuggestions={activeSuggestionRowKey === row.key}
                onOpenSuggestions={openSuggestionsForRow}
                onCloseSuggestions={closeSuggestionsForRow}
                onChange={onRowChange}
                onAdd={onAddRow}
                onRemove={onRemoveRow}
                onQuery={onQueryRow}
                querying={queryingRowKey === row.key}
                queryDisabled={loading || !row.query.trim()}
              />
            ))}
          </tbody>
        </table>
      </div>

      <div className="composer-actions">
        <div className="add-actions">
          <button
            type="button"
            className="add-row-button"
            onClick={onAddRow}
            disabled={rows.length >= maxRows}
          >
            <Plus size={18} weight="bold" aria-hidden="true" />
            添加物料
          </button>
          <span>{rows.length}/{maxRows} 行</span>
        </div>
        <div className="action-group">
          <button type="button" className="clear-button" onClick={onClear}>
            <Broom size={17} aria-hidden="true" />
            清空
          </button>
          <button
            type="button"
            className="primary-button"
            onClick={() => onConfirm()}
            disabled={loading || inputCount === 0}
          >
            {loading ? (
              <SpinnerGap size={18} className="spin" aria-hidden="true" />
            ) : (
              <Check size={18} weight="bold" aria-hidden="true" />
            )}
            查询并填充
          </button>
        </div>
      </div>
    </div>
  );
}
