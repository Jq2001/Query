import { useEffect, useState } from "react";
import {
  CheckCircle,
  SpinnerGap,
  WarningCircle,
  X,
} from "@phosphor-icons/react";
import {
  getAiConfig,
  resetAiConfig,
  saveAiConfig,
  testAiConfig,
} from "../api.js";

const EMPTY_FORM = { baseUrl: "", model: "qwen-main", apiKey: "" };

export function AiConfigDialog({ open, onClose }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [apiKeyConfigured, setApiKeyConfigured] = useState(false);
  const [source, setSource] = useState("ENVIRONMENT");
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [testing, setTesting] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [message, setMessage] = useState({ type: "", text: "" });

  useEffect(() => {
    if (!open) return undefined;
    const controller = new AbortController();
    setLoading(true);
    setMessage({ type: "", text: "" });
    getAiConfig(controller.signal)
      .then((config) => applyConfig(config))
      .catch((error) => {
        if (error?.code !== "REQUEST_ABORTED") {
          setMessage({ type: "error", text: error?.message || "读取模型配置失败" });
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [open]);

  const applyConfig = (config) => {
    setForm({
      baseUrl: config.baseUrl ?? "",
      model: config.model ?? "qwen-main",
      apiKey: "",
    });
    setApiKeyConfigured(Boolean(config.apiKeyConfigured));
    setSource(config.source ?? "ENVIRONMENT");
    setDirty(false);
  };

  const updateField = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }));
    setDirty(true);
    setMessage({ type: "", text: "" });
  };

  const submit = async (event) => {
    event.preventDefault();
    if (saving || testing) return;
    setSaving(true);
    setMessage({ type: "", text: "" });
    try {
      const config = await saveAiConfig({
        baseUrl: form.baseUrl.trim(),
        model: form.model.trim(),
        apiKey: form.apiKey,
      });
      applyConfig(config);
      setMessage({
        type: "success",
        text: "配置已在本次后端运行期间生效，可以关闭窗口开始查询。",
      });
    } catch (error) {
      setMessage({ type: "error", text: error?.message || "保存模型配置失败" });
    } finally {
      setSaving(false);
    }
  };

  const reset = async () => {
    if (saving || testing) return;
    setSaving(true);
    setMessage({ type: "", text: "" });
    try {
      const config = await resetAiConfig();
      applyConfig(config);
      setMessage({
        type: "success",
        text: config.source === "FILE"
          ? "已恢复后端启动时读取的 qwen.properties 配置。"
          : "已恢复为后端启动时的环境变量配置。",
      });
    } catch (error) {
      setMessage({ type: "error", text: error?.message || "恢复配置失败" });
    } finally {
      setSaving(false);
    }
  };

  const testConnection = async () => {
    if (saving || testing || dirty || !apiKeyConfigured) return;
    setTesting(true);
    setMessage({ type: "", text: "" });
    try {
      const result = await testAiConfig();
      setMessage({ type: "success", text: result.message || "千问连接测试成功。" });
    } catch (error) {
      setMessage({ type: "error", text: error?.message || "千问连接测试失败" });
    } finally {
      setTesting(false);
    }
  };

  if (!open) return null;

  return (
    <div className="config-dialog-backdrop" role="presentation">
      <section
        className="config-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="config-dialog-title"
      >
        <header>
          <div>
            <h2 id="config-dialog-title">模型配置</h2>
            <p>仅保存在后端内存中，重启后自动恢复启动配置</p>
          </div>
          <button type="button" className="config-close" onClick={onClose} aria-label="关闭模型配置">
            <X size={19} />
          </button>
        </header>

        {loading ? (
          <div className="config-loading">
            <SpinnerGap size={22} className="spin" />正在读取配置…
          </div>
        ) : (
          <form onSubmit={submit}>
            <label>
              <span>API 地址</span>
              <input
                type="url"
                value={form.baseUrl}
                onChange={(event) => updateField("baseUrl", event.target.value)}
                placeholder="例如：http://127.0.0.1:8000/v1/"
                required
                maxLength={500}
                autoComplete="off"
              />
              <small>填写兼容 OpenAI 接口的基础地址，以 /api/v1/ 或 /v1/ 结尾。</small>
            </label>

            <label>
              <span>模型名称</span>
              <input
                type="text"
                value={form.model}
                onChange={(event) => updateField("model", event.target.value)}
                placeholder="例如：qwen-main"
                required
                maxLength={120}
                autoComplete="off"
              />
            </label>

            <label>
              <span>API Key</span>
              <input
                type="password"
                value={form.apiKey}
                onChange={(event) => updateField("apiKey", event.target.value)}
                placeholder={apiKeyConfigured ? "已配置，留空则保持不变" : "请输入 API Key"}
                required={!apiKeyConfigured}
                maxLength={1000}
                autoComplete="new-password"
              />
              <small>保存后不会回显 Key，也不会写入配置文件或浏览器存储。</small>
            </label>

            <div className="config-state-row">
              <span className={apiKeyConfigured ? "configured" : "unconfigured"}>
                {apiKeyConfigured ? "API Key 已配置" : "API Key 未配置"}
              </span>
              <span>
                {source === "RUNTIME"
                  ? "当前使用页面临时配置"
                  : (source === "FILE" ? "当前使用启动配置文件" : "当前使用启动环境变量")}
              </span>
            </div>

            {message.text ? (
              <div className={`config-message ${message.type}`} role="status">
                {message.type === "success" ? <CheckCircle size={18} weight="fill" /> : <WarningCircle size={18} weight="fill" />}
                {message.text}
              </div>
            ) : null}

            <footer>
              <div className="config-utility-actions">
                <button type="button" className="config-reset-button" onClick={reset} disabled={saving || testing}>
                  恢复启动配置
                </button>
                <button
                  type="button"
                  className="config-test-button"
                  onClick={testConnection}
                  disabled={saving || testing || dirty || !apiKeyConfigured}
                  title={dirty ? "请先保存修改后的配置" : ""}
                >
                  {testing ? <SpinnerGap size={16} className="spin" /> : null}
                  测试连接
                </button>
              </div>
              <div className="config-primary-actions">
                <button type="button" className="config-cancel-button" onClick={onClose}>取消</button>
                <button type="submit" className="config-save-button" disabled={saving || testing}>
                  {saving ? <SpinnerGap size={17} className="spin" /> : null}
                  保存并生效
                </button>
              </div>
            </footer>
          </form>
        )}
      </section>
    </div>
  );
}
