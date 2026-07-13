import { memo, useEffect, useId, useRef, useState } from "react";
import { createPortal } from "react-dom";
import {
  CaretDown,
  MagnifyingGlass,
  Plus,
  SpinnerGap,
  Trash,
  XCircle,
} from "@phosphor-icons/react";
import { getSuggestions } from "../api.js";
import { formatValue } from "../formatters.js";

export const SearchRow = memo(function SearchRow({
  module,
  fields,
  row,
  index,
  canRemove,
  isLast,
  canAdd,
  activeSuggestions,
  onOpenSuggestions,
  onCloseSuggestions,
  onChange,
  onAdd,
  onRemove,
  onQuery,
  querying,
  queryDisabled,
}) {
  const listboxId = useId();
  const rootRef = useRef(null);
  const menuRef = useRef(null);
  const [suggestions, setSuggestions] = useState([]);
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [suggestionError, setSuggestionError] = useState("");
  const [highlightedIndex, setHighlightedIndex] = useState(-1);
  const [menuStyle, setMenuStyle] = useState(null);
  const selectedCode = row.selected?.code ?? "";

  useEffect(() => {
    if (!activeSuggestions) setOpen(false);
  }, [activeSuggestions]);

  useEffect(() => {
    const term = row.query.trim();

    if (!activeSuggestions || (row.selected && term === selectedCode)) {
      setSuggestions([]);
      setSuggestionError("");
      setOpen(false);
      return undefined;
    }

    if (term.length < 2) {
      setSuggestions([]);
      setSuggestionError("");
      setOpen(false);
      setLoading(false);
      return undefined;
    }

    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      setLoading(true);
      setSuggestionError("");
      getSuggestions(module.key, term, controller.signal)
        .then((items) => {
          setSuggestions(items);
          setOpen(true);
          setHighlightedIndex(items.length ? 0 : -1);
        })
        .catch((error) => {
          if (error.code !== "REQUEST_ABORTED") {
            setSuggestions([]);
            setSuggestionError(error.message || "下拉推荐加载失败");
            setOpen(true);
          }
        })
        .finally(() => {
          if (!controller.signal.aborted) setLoading(false);
        });
    }, 260);

    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [activeSuggestions, module.key, row.query, row.selected, selectedCode]);

  useEffect(() => {
    if (!open) return undefined;

    function handlePointerDown(event) {
      if (
        !rootRef.current?.contains(event.target) &&
        !menuRef.current?.contains(event.target)
      ) {
        setOpen(false);
        onCloseSuggestions(row.key);
      }
    }

    document.addEventListener("pointerdown", handlePointerDown);
    return () => document.removeEventListener("pointerdown", handlePointerDown);
  }, [onCloseSuggestions, open, row.key]);

  useEffect(() => {
    if (!open) return undefined;

    function updateMenuPosition() {
      if (!rootRef.current) return;
      const rect = rootRef.current.getBoundingClientRect();
      const viewportGap = 8;
      const estimatedHeight = Math.min(280, Math.max(64, suggestions.length * 45));
      const width = Math.min(rect.width, window.innerWidth - viewportGap * 2);
      const left = Math.min(
        Math.max(viewportGap, rect.left),
        window.innerWidth - width - viewportGap,
      );
      const spaceBelow = window.innerHeight - rect.bottom - viewportGap;
      const showAbove = spaceBelow < estimatedHeight && rect.top > spaceBelow;
      const top = showAbove
        ? Math.max(viewportGap, rect.top - estimatedHeight - 6)
        : rect.bottom + 6;
      setMenuStyle({ top: `${top}px`, left: `${left}px`, width: `${width}px` });
    }

    updateMenuPosition();
    window.addEventListener("resize", updateMenuPosition);
    window.addEventListener("scroll", updateMenuPosition, true);

    return () => {
      window.removeEventListener("resize", updateMenuPosition);
      window.removeEventListener("scroll", updateMenuPosition, true);
    };
  }, [open, row.query, suggestions.length]);

  function chooseSuggestion(item) {
    onChange(row.key, {
      query: item.code,
      selected: item,
      record: null,
      error: "",
    });
    setSuggestions([]);
    setOpen(false);
    setHighlightedIndex(-1);
    onCloseSuggestions(row.key);
  }

  function handleInput(event) {
    onOpenSuggestions(row.key);
    onChange(row.key, {
      query: event.target.value,
      selected:
        row.selected && event.target.value === row.selected.code
          ? row.selected
          : null,
      record: null,
      error: "",
    });
  }

  function handleKeyDown(event) {
    if (!open || !suggestions.length) return;

    if (event.key === "ArrowDown") {
      event.preventDefault();
      setHighlightedIndex((current) =>
        Math.min(current + 1, suggestions.length - 1),
      );
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      setHighlightedIndex((current) => Math.max(current - 1, 0));
    } else if (event.key === "Enter" && highlightedIndex >= 0) {
      event.preventDefault();
      chooseSuggestion(suggestions[highlightedIndex]);
    } else if (event.key === "Escape") {
      setOpen(false);
      onCloseSuggestions(row.key);
    }
  }

  const suggestionMenu =
    open && menuStyle
      ? createPortal(
          <div
            className="suggestion-menu"
            id={listboxId}
            role="listbox"
            ref={menuRef}
            style={menuStyle}
          >
            {suggestionError ? (
              <div className="suggestion-empty error-text">{suggestionError}</div>
            ) : suggestions.length ? (
              suggestions.map((item, itemIndex) => (
                <button
                  type="button"
                  role="option"
                  aria-selected={highlightedIndex === itemIndex}
                  className={highlightedIndex === itemIndex ? "highlighted" : ""}
                  key={`${item.id}-${item.code}`}
                  onPointerMove={() => setHighlightedIndex(itemIndex)}
                  onClick={() => chooseSuggestion(item)}
                >
                  <strong>{item.code}</strong>
                  <span>{item.name || "未命名物料"}</span>
                </button>
              ))
            ) : (
              <div className="suggestion-empty">
                未找到匹配记录，请尝试其他关键词
              </div>
            )}
          </div>,
          document.body,
        )
      : null;

  return (
    <tr className={`${row.error ? "has-error" : ""} ${row.status === "querying" ? "is-querying" : ""}`}>
      <td className="row-number">{index + 1}</td>
      <td className="search-cell" ref={rootRef}>
        <div className="search-control">
          <div
            className={`search-input ${
              row.record ? "filled" : row.selected ? "selected" : ""
            }`}
          >
            <input
              value={row.query}
              onChange={handleInput}
              onFocus={() => {
                onOpenSuggestions(row.key);
                if (suggestions.length || suggestionError) setOpen(true);
              }}
              onKeyDown={handleKeyDown}
              placeholder={module.placeholder}
              role="combobox"
              aria-autocomplete="list"
              aria-expanded={open}
              aria-controls={listboxId}
              aria-invalid={Boolean(row.error)}
            />
            {loading ? (
              <SpinnerGap size={18} className="spin" aria-hidden="true" />
            ) : row.query ? (
              <button
                type="button"
                className="input-icon-button"
                onClick={() =>
                  onChange(row.key, {
                    query: "",
                    selected: null,
                    record: null,
                    error: "",
                  })
                }
                aria-label="清除当前输入"
              >
                <XCircle size={18} aria-hidden="true" />
              </button>
            ) : (
              <MagnifyingGlass size={18} aria-hidden="true" />
            )}
            <CaretDown size={16} aria-hidden="true" />
          </div>

          <button
            type="button"
            className="row-query-button"
            onClick={() => onQuery(row.key)}
            disabled={queryDisabled}
            title="查询并填充本行"
            aria-label={`查询并填充第 ${index + 1} 行`}
          >
            {querying ? (
              <SpinnerGap size={17} className="spin" aria-hidden="true" />
            ) : (
              <MagnifyingGlass size={17} weight="bold" aria-hidden="true" />
            )}
          </button>
        </div>

        {suggestionMenu}
        {row.error ? <div className="row-error">{row.error}</div> : null}
      </td>

      {fields.map((field) => {
        const value = row.record?.fields?.[field.key];
        return (
          <td key={field.key} title={String(value ?? "")}>
            {formatValue(value, field.type)}
          </td>
        );
      })}

      <td className="row-actions">
        {isLast && canAdd ? (
          <button type="button" onClick={onAdd} aria-label="添加一行">
            <Plus size={18} weight="bold" aria-hidden="true" />
          </button>
        ) : null}
        {canRemove ? (
          <button
            type="button"
            onClick={() => onRemove(row.key)}
            aria-label="删除本行"
          >
            <Trash size={18} aria-hidden="true" />
          </button>
        ) : null}
      </td>
    </tr>
  );
});
