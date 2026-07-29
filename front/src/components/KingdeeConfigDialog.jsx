import { useEffect, useState } from "react";
import {
  CheckCircle,
  SpinnerGap,
  WarningCircle,
  X,
} from "@phosphor-icons/react";
import {
  getKingdeeConfig,
  resetKingdeeConfig,
  saveKingdeeConfig,
  testKingdeeConfig,
} from "../api.js";

const EMPTY_FORM = {
  serverUrl: "",
  accountId: "",
  appId: "",
  appSecret: "",
  userName: "",
  languageId: "2052",
  organizationNumber: "",
};

export function KingdeeConfigDialog({ open, onClose }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [appSecretConfigured, setAppSecretConfigured] = useState(false);
  const [connectionTestAvailable, setConnectionTestAvailable] = useState(false);
  const [source, setSource] = useState("FILE");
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
    getKingdeeConfig(controller.signal)
      .then((config) => applyConfig(config))
      .catch((error) => {
        if (error?.code !== "REQUEST_ABORTED") {
          setMessage({ type: "error", text: error?.message || "读取金蝶配置失败" });
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [open]);

  const applyConfig = (config) => {
    setForm({
      serverUrl: config.serverUrl ?? "",
      accountId: config.accountId ?? "",
      appId: config.appId ?? "",
      appSecret: "",
      userName: config.userName ?? "",
      languageId: String(config.languageId ?? 2052),
      organizationNumber: config.organizationNumber ?? "",
    });
    setAppSecretConfigured(Boolean(config.appSecretConfigured));
    setConnectionTestAvailable(Boolean(config.connectionTestAvailable));
    setSource(config.source ?? "FILE");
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
      const config = await saveKingdeeConfig({
        serverUrl: form.serverUrl.trim(),
        accountId: form.accountId.trim(),
        appId: form.appId.trim(),
        appSecret: form.appSecret,
        userName: form.userName.trim(),
        languageId: Number(form.languageId),
        organizationNumber: form.organizationNumber.trim(),
      });
      applyConfig(config);
      setMessage({
        type: "success",
        text: "配置已在本次后端运行期间生效，不会写入 kdwebapi.properties。",
      });
    } catch (error) {
      setMessage({ type: "error", text: error?.message || "保存金蝶配置失败" });
    } finally {
      setSaving(false);
    }
  };

  const reset = async () => {
    if (saving || testing) return;
    setSaving(true);
    setMessage({ type: "", text: "" });
    try {
      const config = await resetKingdeeConfig();
      applyConfig(config);
      setMessage({ type: "success", text: "已恢复后端启动时读取的 kdwebapi.properties 配置。" });
    } catch (error) {
      setMessage({ type: "error", text: error?.message || "恢复金蝶配置失败" });
    } finally {
      setSaving(false);
    }
  };

  const testConnection = async () => {
    if (saving || testing || dirty || !appSecretConfigured || !connectionTestAvailable) return;
    setTesting(true);
    setMessage({ type: "", text: "" });
    try {
      const result = await testKingdeeConfig();
      setMessage({ type: "success", text: result.message || "金蝶连接测试成功。" });
    } catch (error) {
      setMessage({ type: "error", text: error?.message || "金蝶连接测试失败" });
    } finally {
      setTesting(false);
    }
  };

  if (!open) return null;

  return (
    <div className="config-dialog-backdrop" role="presentation">
      <section
        className="config-dialog kingdee-config-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="kingdee-config-dialog-title"
      >
        <header>
          <div>
            <h2 id="kingdee-config-dialog-title">金蝶配置</h2>
            <p>仅保存在后端内存中，重启后恢复 kdwebapi.properties</p>
          </div>
          <button type="button" className="config-close" onClick={onClose} aria-label="关闭金蝶配置">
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
              <span>金蝶服务器地址</span>
              <input
                type="url"
                value={form.serverUrl}
                onChange={(event) => updateField("serverUrl", event.target.value)}
                placeholder="例如：http://金蝶服务器/K3Cloud/"
                required
                maxLength={500}
                autoComplete="off"
              />
            </label>

            <div className="config-field-grid">
              <label>
                <span>数据中心代码或 ID</span>
                <input
                  type="text"
                  value={form.accountId}
                  onChange={(event) => updateField("accountId", event.target.value)}
                  required
                  maxLength={200}
                  autoComplete="off"
                />
              </label>
              <label>
                <span>集成用户名</span>
                <input
                  type="text"
                  value={form.userName}
                  onChange={(event) => updateField("userName", event.target.value)}
                  required
                  maxLength={200}
                  autoComplete="off"
                />
              </label>
              <label>
                <span>应用 ID</span>
                <input
                  type="text"
                  value={form.appId}
                  onChange={(event) => updateField("appId", event.target.value)}
                  required
                  maxLength={200}
                  autoComplete="off"
                />
              </label>
              <label>
                <span>应用密钥</span>
                <input
                  type="password"
                  value={form.appSecret}
                  onChange={(event) => updateField("appSecret", event.target.value)}
                  placeholder={appSecretConfigured ? "已配置，留空则保持不变" : "请输入应用密钥"}
                  required={!appSecretConfigured}
                  maxLength={1000}
                  autoComplete="new-password"
                />
              </label>
              <label>
                <span>语言 ID</span>
                <input
                  type="number"
                  value={form.languageId}
                  onChange={(event) => updateField("languageId", event.target.value)}
                  min="1"
                  max="999999"
                  required
                />
              </label>
              <label>
                <span>组织编码（可选）</span>
                <input
                  type="text"
                  value={form.organizationNumber}
                  onChange={(event) => updateField("organizationNumber", event.target.value)}
                  maxLength={200}
                  autoComplete="off"
                />
              </label>
            </div>

            <small className="config-secret-note">应用密钥保存后不会回显，也不会写入配置文件或浏览器存储。</small>

            <div className="config-state-row">
              <span className={appSecretConfigured ? "configured" : "unconfigured"}>
                {appSecretConfigured ? "应用密钥已配置" : "应用密钥未配置"}
              </span>
              <span>{source === "RUNTIME" ? "当前使用页面临时配置" : "当前使用启动配置文件"}</span>
            </div>

            {!connectionTestAvailable ? (
              <div className="config-message notice" role="status">
                <WarningCircle size={18} weight="fill" />
                当前使用模拟物料数据，部署为真实金蝶模式后才能测试连接。
              </div>
            ) : null}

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
                  disabled={saving || testing || dirty || !appSecretConfigured || !connectionTestAvailable}
                  title={!connectionTestAvailable ? "当前为模拟物料模式" : (dirty ? "请先保存修改后的配置" : "")}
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
