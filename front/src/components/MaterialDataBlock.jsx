import { ArrowClockwise } from "@phosphor-icons/react";
import { formatValue, statusTone } from "../formatters.js";

export function MaterialDataBlock({ columns, records, hasMore, onLoadMore, loading }) {
  if (!records?.length) return null;

  return (
    <section className="chat-data-block" aria-label="物料查询结果">
      <div className="chat-result-summary">
        <strong>{records.length} 条结果</strong>
        <span>数据来自物料档案</span>
      </div>
      <div className="chat-result-scroll">
        <table className="chat-result-table">
          <thead>
            <tr>
              {columns.map((column) => (
                <th key={column.key}>{column.label}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {records.map((record, rowIndex) => (
              <tr key={`${record.FNumber ?? "material"}-${rowIndex}`}>
                {columns.map((column) => {
                  const value = record[column.key];
                  return (
                    <td key={column.key} title={formatValue(value, column.type)}>
                      {column.type === "status" && value ? (
                        <span className={`data-status ${statusTone(value)}`}>
                          {formatValue(value, column.type)}
                        </span>
                      ) : (
                        formatValue(value, column.type)
                      )}
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {hasMore ? (
        <div className="chat-result-footer">
          <span>还有更多符合条件的物料</span>
          <button type="button" onClick={onLoadMore} disabled={loading}>
            <ArrowClockwise size={16} className={loading ? "spin" : ""} />
            加载更多
          </button>
        </div>
      ) : null}
    </section>
  );
}
