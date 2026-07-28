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

    /** 每个会话保留的最大消息数 */
    private static final int MAX_HISTORY = 10;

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

        // 裁剪到最近 N 条
        if (history.size() > MAX_HISTORY) {
            history = new ArrayList<>(history.subList(history.size() - MAX_HISTORY, history.size()));
            sessions.put(sessionId, history);
        }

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
