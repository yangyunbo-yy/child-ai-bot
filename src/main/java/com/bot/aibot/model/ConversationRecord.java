package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 持久化的会话记录 — 每条对应一次消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationRecord {
    private String childId;         // 孩子唯一ID
    private String sessionId;       // 会话ID
    private String role;            // "user" | "assistant"
    private String content;         // 消息内容
    private String ageGroup;        // 年龄段
    private long timestamp;         // epoch millis
}
