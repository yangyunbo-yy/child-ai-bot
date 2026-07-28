package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 文本对话请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {
    private String text;                // 用户输入文本
    private String ageGroup;            // "2-4" | "5-7"
    private String sessionId;           // 会话 ID
    private List<String> newWords;      // 本次已学新词
    private String childName;           // 孩子名称（可选）
    private String childId;             // 孩子唯一 ID（可选，不传则用 sessionId 替代）
    private String mode;                // 对话模式: free/story/game/riddle（默认 free）
}
