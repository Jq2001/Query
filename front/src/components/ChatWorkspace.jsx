import { useCallback, useEffect, useRef, useState } from "react";
import {
  ArrowUp,
  ChatCircleDots,
  Database,
  GearSix,
  Plus,
  SpinnerGap,
  Sparkle,
} from "@phosphor-icons/react";
import { resetChatConversation, sendChatMessage } from "../api.js";
import { AiConfigDialog } from "./AiConfigDialog.jsx";
import { KingdeeConfigDialog } from "./KingdeeConfigDialog.jsx";
import { MaterialDataBlock } from "./MaterialDataBlock.jsx";

let messageSequence = 1;

function welcomeMessage() {
  return {
    id: `message-${messageSequence++}`,
    role: "assistant",
    text: "你好，我可以帮你查询物料信息。你可以按牌号、规范号、物料编码、名称或数据状态来提问。",
    columns: [],
    records: [],
    hasMore: false,
  };
}

function describeChatError(error) {
  if (error?.code === "REQUEST_TIMEOUT") {
    return "查询时间较长，请稍后重新发送。";
  }
  if (error?.code === "AI_SERVICE_ERROR") {
    return "暂时无法理解这条问题，请稍后重试或换一种说法。";
  }
  if (error?.code === "NETWORK_ERROR") {
    return "无法连接查询服务，请确认后端已经启动。";
  }
  return error?.message || "查询失败，请稍后重试。";
}

const EXAMPLES = [
  "查询牌号为 LTP220、数据状态为已审核的物料",
  "规范号为 HB6826-33285 的物料有哪些",
  "查看物料编码 100101010100007 的详情",
];

function isLocalConfigurationAllowed() {
  return ["localhost", "127.0.0.1", "::1", "[::1]"].includes(
    window.location.hostname,
  );
}

export function ChatWorkspace() {
  const [messages, setMessages] = useState(() => [welcomeMessage()]);
  const [conversationId, setConversationId] = useState("");
  const [draft, setDraft] = useState("");
  const [loading, setLoading] = useState(false);
  const [configOpen, setConfigOpen] = useState(false);
  const [kingdeeConfigOpen, setKingdeeConfigOpen] = useState(false);
  const requestRef = useRef(null);
  const endRef = useRef(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [messages, loading]);

  useEffect(
    () => () => requestRef.current?.abort(),
    [],
  );

  const send = useCallback(
    async (rawMessage) => {
      const text = rawMessage.trim();
      if (!text || loading) return;

      const controller = new AbortController();
      requestRef.current?.abort();
      requestRef.current = controller;
      setDraft("");
      setLoading(true);
      setMessages((current) => [
        ...current,
        { id: `message-${messageSequence++}`, role: "user", text },
      ]);

      try {
        const response = await sendChatMessage(
          conversationId || null,
          text,
          controller.signal,
        );
        setConversationId(response.conversationId);
        setMessages((current) => [
          ...current,
          {
            id: `message-${messageSequence++}`,
            role: "assistant",
            text: response.assistantMessage,
            columns: response.columns ?? [],
            records: response.records ?? [],
            hasMore: Boolean(response.hasMore),
          },
        ]);
      } catch (error) {
        if (error?.code === "REQUEST_ABORTED") return;
        setMessages((current) => [
          ...current,
          {
            id: `message-${messageSequence++}`,
            role: "assistant",
            text: describeChatError(error),
            error: true,
          },
        ]);
      } finally {
        if (requestRef.current === controller) {
          requestRef.current = null;
          setLoading(false);
        }
      }
    },
    [conversationId, loading],
  );

  const startNewConversation = useCallback(() => {
    requestRef.current?.abort();
    if (conversationId) {
      resetChatConversation(conversationId).catch(() => null);
    }
    setConversationId("");
    setDraft("");
    setLoading(false);
    setMessages([welcomeMessage()]);
  }, [conversationId]);

  const submit = (event) => {
    event.preventDefault();
    send(draft);
  };

  const onComposerKeyDown = (event) => {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      send(draft);
    }
  };

  return (
    <main className="chat-workspace">
      <div className="chat-titlebar">
        <div>
          <span className="assistant-mark" aria-hidden="true"><Sparkle size={18} weight="fill" /></span>
          <div>
            <h1>物料智能查询</h1>
            <p>用自然语言直接查询物料档案</p>
          </div>
        </div>
        <div className="chat-title-actions">
          {isLocalConfigurationAllowed() ? (
            <>
              <button type="button" className="config-open-button" onClick={() => setKingdeeConfigOpen(true)}>
                <Database size={17} />金蝶配置
              </button>
              <button type="button" className="config-open-button" onClick={() => setConfigOpen(true)}>
                <GearSix size={17} />模型配置
              </button>
            </>
          ) : null}
          <button type="button" className="new-chat-button" onClick={startNewConversation}>
            <Plus size={16} />新对话
          </button>
        </div>
      </div>

      <section className="chat-thread" aria-live="polite">
        <div className="chat-thread-inner">
          {messages.map((message, index) => (
            <article className={`chat-message ${message.role}`} key={message.id}>
              {message.role === "assistant" ? (
                <div className="message-avatar" aria-hidden="true">
                  <ChatCircleDots size={19} weight="fill" />
                </div>
              ) : null}
              <div className="message-content">
                <div className={`message-bubble ${message.error ? "error" : ""}`}>
                  {message.text}
                </div>
                <MaterialDataBlock
                  columns={message.columns ?? []}
                  records={message.records ?? []}
                  hasMore={Boolean(message.hasMore && index === messages.length - 1)}
                  onLoadMore={() => send("加载更多")}
                  loading={loading}
                />
                {index === 0 ? (
                  <div className="chat-examples" aria-label="查询示例">
                    {EXAMPLES.map((example) => (
                      <button type="button" key={example} onClick={() => send(example)}>
                        {example}
                      </button>
                    ))}
                  </div>
                ) : null}
              </div>
            </article>
          ))}
          {loading ? (
            <article className="chat-message assistant pending-message">
              <div className="message-avatar" aria-hidden="true">
                <ChatCircleDots size={19} weight="fill" />
              </div>
              <div className="message-bubble typing-indicator">
                <SpinnerGap size={18} className="spin" />
                正在理解并查询物料数据…
              </div>
            </article>
          ) : null}
          <div ref={endRef} />
        </div>
      </section>

      <div className="chat-composer-wrap">
        <form className="chat-composer" onSubmit={submit}>
          <textarea
            value={draft}
            onChange={(event) => setDraft(event.target.value)}
            onKeyDown={onComposerKeyDown}
            placeholder="例如：查询牌号为 LTP220、数据状态为已审核的物料"
            rows={1}
            maxLength={500}
            disabled={loading}
            aria-label="输入物料查询问题"
          />
          <button type="submit" disabled={!draft.trim() || loading} aria-label="发送">
            <ArrowUp size={19} weight="bold" />
          </button>
        </form>
        <p>按 Enter 发送，Shift + Enter 换行 · 查询结果最多返回 50 条</p>
      </div>

      <AiConfigDialog open={configOpen} onClose={() => setConfigOpen(false)} />
      <KingdeeConfigDialog open={kingdeeConfigOpen} onClose={() => setKingdeeConfigOpen(false)} />
    </main>
  );
}
