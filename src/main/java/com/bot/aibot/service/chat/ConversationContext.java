package com.bot.aibot.service.chat;

import com.bot.aibot.model.ChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对话上下文管理器
 * <p>
 * 维护每个会话的历史记录，跟踪最后活跃时间，支持超时检测和主动引导轮次控制。
 */
@Slf4j
@Component
public class ConversationContext {

    /** 每个会话保留的最大 token 数（近似：1中文≈2token，1英文≈1token） */
    private static final int MAX_HISTORY_TOKENS = 2000;

    /** 最近 N 条消息始终保留（不被摘要） */
    private static final int KEEP_RECENT = 4;

    /** 主动引导超时（秒）— 孩子 30 秒不说话，AI 主动开口 */
    public static final int PROACTIVE_TIMEOUT_SECONDS = 30;

    /** 会话过期时间（秒）— 5 分钟无交互，会话结束 */
    public static final int SESSION_EXPIRE_SECONDS = 300;

    /** 主动引导轮次上限 */
    public static final int MAX_PROACTIVE_ROUNDS = 3;

    /** sessionId → 消息列表 */
    private final Map<String, List<ChatMessage>> sessions = new ConcurrentHashMap<>();

    /** sessionId → 最后活跃时间 */
    private final Map<String, LocalDateTime> lastActiveTimes = new ConcurrentHashMap<>();

    /** sessionId → 创建时间 */
    private final Map<String, LocalDateTime> sessionCreatedTimes = new ConcurrentHashMap<>();

    /** sessionId → 主动引导轮次 */
    private final Map<String, Integer> proactiveRounds = new ConcurrentHashMap<>();

    /**
     * 添加用户消息并更新活跃时间
     */
    public synchronized List<ChatMessage> addUserMessage(String sessionId, String text) {
        var history = sessions.computeIfAbsent(sessionId, k -> {
            sessionCreatedTimes.put(sessionId, LocalDateTime.now());
            return new ArrayList<>();
        });

        history.add(ChatMessage.builder()
                .role("user")
                .content(text)
                .timestamp(LocalDateTime.now())
                .build());

        // 智能裁剪：保留最近 KEEP_RECENT 条 + 不超过 MAX_HISTORY_TOKENS
        history = trimToTokens(history, sessionId);

        // 用户回来了，重置主动引导计数
        proactiveRounds.put(sessionId, 0);
        lastActiveTimes.put(sessionId, LocalDateTime.now());
        return new ArrayList<>(history);
    }

    /**
     * 添加 AI 回复并更新活跃时间
     */
    public synchronized void addAssistantMessage(String sessionId, String reply, List<String> words) {
        var history = sessions.get(sessionId);
        if (history != null) {
            history.add(ChatMessage.builder()
                    .role("assistant")
                    .content(reply)
                    .words(words)
                    .timestamp(LocalDateTime.now())
                    .build());
        }
        lastActiveTimes.put(sessionId, LocalDateTime.now());
    }

    /**
     * 基于 token 数的智能裁剪
     * <p>
     * 参考 HiKid/pi-agent-core 策略：保留最近 KEEP_RECENT 条完整消息，
     * 然后从更早的消息开始丢弃，直到总 token 数不超过 MAX_HISTORY_TOKENS。
     */
    private List<ChatMessage> trimToTokens(List<ChatMessage> messages, String sessionId) {
        if (messages.size() <= KEEP_RECENT + 1) return messages;

        // 从后往前计算 token 总和
        int totalTokens = 0;
        int trimIndex = 0;
        for (int i = messages.size() - 1; i >= 0; i--) {
            totalTokens += estimateTokens(messages.get(i).getContent());
            if (i < messages.size() - KEEP_RECENT && totalTokens > MAX_HISTORY_TOKENS) {
                trimIndex = i + 1;  // 保留 index 之后的消息
                break;
            }
        }

        if (trimIndex > 0 && trimIndex < messages.size()) {
            var trimmed = new ArrayList<>(messages.subList(trimIndex, messages.size()));
            log.debug("Trimmed session {} from {} to {} msgs ({} tokens)",
                    sessionId, messages.size(), trimmed.size(), totalTokens);
            return trimmed;
        }
        return messages;
    }

    /** 估算文本的 token 数（中文≈2, 英文/数字≈1） */
    private int estimateTokens(String text) {
        if (text == null) return 0;
        int tokens = 0;
        for (char c : text.toCharArray()) {
            tokens += (c > 0x4e00 && c < 0x9fff) ? 2 : 1; // CJK 区域
        }
        // 粗略估算：每 4 字符 = 1 token
        return Math.max(1, tokens / 4);
    }

    /**
     * 获取消息历史
     */
    public List<ChatMessage> getHistory(String sessionId) {
        var history = sessions.get(sessionId);
        return history != null ? new ArrayList<>(history) : List.of();
    }

    /**
     * 判断会话是否需要主动引导（距上次交互超过 30 秒且引导轮次未耗尽）
     */
    public boolean shouldProactive(String sessionId) {
        var lastActive = lastActiveTimes.get(sessionId);
        if (lastActive == null) return false;
        var rounds = proactiveRounds.getOrDefault(sessionId, 0);
        if (rounds >= MAX_PROACTIVE_ROUNDS) return false;
        return ChronoUnit.SECONDS.between(lastActive, LocalDateTime.now()) >= PROACTIVE_TIMEOUT_SECONDS;
    }

    /**
     * 获取当前主动引导轮次
     */
    public int getProactiveRound(String sessionId) {
        return proactiveRounds.getOrDefault(sessionId, 0);
    }

    /**
     * 增加主动引导轮次
     */
    public synchronized void incrementProactiveRound(String sessionId) {
        proactiveRounds.merge(sessionId, 1, Integer::sum);
    }

    /**
     * 判断会话是否已过期（5 分钟无交互）
     */
    public boolean isExpired(String sessionId) {
        var lastActive = lastActiveTimes.get(sessionId);
        if (lastActive == null) return true;
        return ChronoUnit.SECONDS.between(lastActive, LocalDateTime.now()) >= SESSION_EXPIRE_SECONDS;
    }

    /**
     * 清理过期会话
     */
    public void cleanExpired() {
        var now = LocalDateTime.now();
        sessions.entrySet().removeIf(entry -> {
            var created = sessionCreatedTimes.get(entry.getKey());
            return created != null && ChronoUnit.SECONDS.between(created, now) > SESSION_EXPIRE_SECONDS * 2;
        });
        lastActiveTimes.entrySet().removeIf(e -> !sessions.containsKey(e.getKey()));
        sessionCreatedTimes.entrySet().removeIf(e -> !sessions.containsKey(e.getKey()));
        proactiveRounds.entrySet().removeIf(e -> !sessions.containsKey(e.getKey()));
    }
}
