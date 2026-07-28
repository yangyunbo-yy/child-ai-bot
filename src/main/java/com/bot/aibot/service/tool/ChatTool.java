package com.bot.aibot.service.tool;

import java.util.Map;

/**
 * MCP 工具接口 — 每个工具提供定义 schema 和执行逻辑
 */
public interface ChatTool {

    /** 工具名称（Ollama function calling 用） */
    String getName();

    /** 工具描述 */
    String getDescription();

    /** 工具的 JSON Schema 参数定义（Ollama tools 格式） */
    Map<String, Object> getParametersSchema();

    /** 执行工具 */
    ToolResult execute(Map<String, Object> arguments);
}
