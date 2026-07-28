package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    private String role;        // "user" | "assistant" | "system"
    private String content;     // 消息内容
    private LocalDateTime timestamp;

    /** 关联的知识点列表（仅 assistant 消息有） */
    private List<String> words;
}
