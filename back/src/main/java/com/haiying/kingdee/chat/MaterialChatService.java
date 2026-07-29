package com.haiying.kingdee.chat;

import com.haiying.kingdee.dto.ChatResponse;
import com.haiying.kingdee.dto.ChatRequest;
import com.haiying.kingdee.module.ModuleDefinition;
import com.haiying.kingdee.module.ModuleRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class MaterialChatService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(MaterialChatService.class);

    private final ModuleRegistry moduleRegistry;
    private final MaterialQueryPlanner planner;
    private final MaterialQueryPlanValidator validator;
    private final MaterialSearchService searchService;
    private final ChatSessionStore sessionStore;

    public MaterialChatService(
            ModuleRegistry moduleRegistry,
            MaterialQueryPlanner planner,
            MaterialQueryPlanValidator validator,
            MaterialSearchService searchService,
            ChatSessionStore sessionStore
    ) {
        this.moduleRegistry = moduleRegistry;
        this.planner = planner;
        this.validator = validator;
        this.searchService = searchService;
        this.sessionStore = sessionStore;
    }

    public ChatResponse chat(ChatRequest request) {
        ChatSession session = sessionStore.getOrCreate(request.getConversationId());
        ModuleDefinition module = moduleRegistry.require("materials");
        synchronized (session) {
            String message = request.getMessage().trim();
            boolean loadMore = isLoadMore(message);
            MaterialQueryPlan plan;
            int offset;

            if (loadMore) {
                plan = session.getLastPlan();
                if (plan == null) {
                    return ChatResponse.clarification(
                            session.getId(), "请先告诉我要查询什么物料。"
                    );
                }
                if (!session.isHasMore()) {
                    return ChatResponse.clarification(
                            session.getId(), "当前查询已经没有更多结果了。"
                    );
                }
                offset = session.getNextOffset();
            } else {
                long planningStartedAt = System.nanoTime();
                try {
                    plan = validator.validate(
                            planner.plan(message, session.getLastPlan(), module),
                            module
                    );
                } finally {
                    LOGGER.info(
                            "chat_plan_elapsed_ms={}",
                            elapsedMillis(planningStartedAt)
                    );
                }
                if ("CLARIFY".equals(plan.getAction())) {
                    return ChatResponse.clarification(
                            session.getId(), plan.getClarificationQuestion()
                    );
                }
                offset = 0;
            }

            long searchStartedAt = System.nanoTime();
            MaterialSearchResult result;
            try {
                result = searchService.search(module, plan, offset);
            } finally {
                LOGGER.info(
                        "chat_material_search_elapsed_ms={}",
                        elapsedMillis(searchStartedAt)
                );
            }
            int nextOffset = offset + result.getRecords().size();
            session.update(plan, nextOffset, result.isHasMore());
            return new ChatResponse(
                    session.getId(),
                    "OK",
                    assistantMessage(
                            result.getRecords().size(), result.isHasMore(), loadMore
                    ),
                    result.getColumns(),
                    result.getRecords(),
                    result.isHasMore(),
                    result.getSource()
            );
        }
    }

    public void reset(String conversationId) {
        sessionStore.remove(conversationId);
    }

    private boolean isLoadMore(String message) {
        String normalized = message.replaceAll("[\\s，,。.!！?？]", "")
                .toLowerCase(Locale.ROOT);
        return "加载更多".equals(normalized)
                || "继续加载".equals(normalized)
                || "继续".equals(normalized)
                || "下一页".equals(normalized)
                || "查看更多".equals(normalized);
    }

    private String assistantMessage(int count, boolean hasMore, boolean loadMore) {
        if (count == 0) {
            return "没有查到符合这些条件的物料。你可以换一个条件继续问我。";
        }
        String prefix = loadMore ? "继续为你列出 " : "查询到 ";
        if (hasMore) {
            return prefix + count + " 条物料，还有更多结果。需要时点击“加载更多”。";
        }
        return prefix + count + " 条物料，结果已全部列出。";
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }
}
