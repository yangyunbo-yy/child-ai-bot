package com.bot.aibot.service.tool;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * 工具执行结果
 */
@Data
@Builder
@AllArgsConstructor
public class ToolResult {
    private boolean success;
    private String message;       // 给 LLM 的文本结果
    private Object data;          // 原始数据（可选）
}
