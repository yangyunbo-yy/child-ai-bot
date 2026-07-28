package com.bot.aibot.service.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 工具注册中心 — 管理所有可用的 MCP 工具
 */
@Slf4j
@Service
public class ChatToolRegistry {

    private final Map<String, ChatTool> tools = new LinkedHashMap<>();

    public ChatToolRegistry(List<ChatTool> toolList) {
        for (var tool : toolList) {
            tools.put(tool.getName(), tool);
            log.info("Registered tool: {}", tool.getName());
        }
    }

    /** 获取所有工具的 Ollama 格式定义 */
    public List<Map<String, Object>> getToolDefinitions() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var tool : tools.values()) {
            Map<String, Object> function = new LinkedHashMap<>();
            function.put("name", tool.getName());
            function.put("description", tool.getDescription());
            function.put("parameters", tool.getParametersSchema());

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("type", "function");
            entry.put("function", function);
            result.add(entry);
        }
        return result;
    }

    /** 执行工具调用 */
    public ToolResult executeTool(String name, Map<String, Object> args) {
        var tool = tools.get(name);
        if (tool == null) {
            log.warn("Unknown tool: {}", name);
            return ToolResult.builder().success(false)
                    .message("未知工具: " + name).build();
        }
        log.info("Executing tool: {} with args={}", name, args);
        return tool.execute(args);
    }

    /** 是否有可用工具 */
    public boolean hasTools() {
        return !tools.isEmpty();
    }
}
