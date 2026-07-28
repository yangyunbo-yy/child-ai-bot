package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 对话响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    private String reply;               // AI 回复文本
    private String emotion;             // 情感状态: happy/thinking/listening/surprised/waiting
    private List<String> words;         // 本次涉及的知识点
    private String audioUrl;            // TTS 音频 URL（可选）
    private String modelSource;         // "deepseek" | "ollama" | "offline" | "proactive"
    private boolean proactive;          // 是否为主动引导消息
}
