package com.bot.aibot.service.chat;

import com.bot.aibot.config.LlmConfig;
import com.bot.aibot.model.ChatMessage;
import com.bot.aibot.service.tool.ChatToolRegistry;
import com.bot.aibot.service.tool.ToolResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * LLM 路由服务 — 支持 DeepSeek（云端主模型）+ Ollama（本地兜底）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LlmRouter {

    private final LlmConfig llmConfig;
    private final RestTemplate restTemplate;
    private final ChatToolRegistry toolRegistry;

    private static final int MAX_TOOL_ROUNDS = 5;

    public String chat(String systemPrompt, List<ChatMessage> history) {
        return chat(systemPrompt, history, "");
    }

    public String chat(String systemPrompt, List<ChatMessage> history, String profileDesc) {
        // 构建 messages 数组
        var messages = buildMessages(systemPrompt, history, profileDesc);
        String modelSource;

        // 先试 DeepSeek
        if ("deepseek_first".equals(llmConfig.getStrategy())
                && llmConfig.getDeepseekApiKey() != null
                && !llmConfig.getDeepseekApiKey().isBlank()) {
            try {
                String reply = callDeepSeek(messages);
                if (reply != null) {
                    log.info("DeepSeek replied ({}ms)", "...");
                    return reply;
                }
            } catch (Exception e) {
                log.warn("DeepSeek failed, falling back to Ollama: {}", e.getMessage(), e);
            }
        }

        // 兜底：Ollama
        try {
            return callOllama(messages);
        } catch (Exception e) {
            log.error("Ollama also failed: {}", e.getMessage());
            return "哎呀，我走神了，能再说一遍吗？😊";
        }
    }

    /** 调用 DeepSeek API（OpenAI 兼容格式，支持工具调用） */
    @SuppressWarnings("unchecked")
    private String callDeepSeek(List<Map<String, Object>> messages) {
        return callDeepSeekWithTools(messages, 0);
    }

    @SuppressWarnings("unchecked")
    private String callDeepSeekWithTools(List<Map<String, Object>> messages, int round) {
        if (round >= MAX_TOOL_ROUNDS) return "我在想呢，你再说一遍好吗？";

        String url = llmConfig.getDeepseekUrl() + "/chat/completions";
        int total = messages.size();
        if (total > 0) {
            var last = messages.get(total - 1);
            log.info("DeepSeek msgs={}, last=({}) '{}'", total,
                    last.get("role"), truncate((String) last.getOrDefault("content", ""), 40));
        }

        var body = new LinkedHashMap<String, Object>();
        String model = llmConfig.getDeepseekModel();
        log.info("DeepSeek using model: {}", model);
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", false);
        body.put("temperature", 0.0);

        // 第一轮才传 tools
        if (round == 0 && toolRegistry.hasTools()) {
            body.put("tools", toolRegistry.getToolDefinitions());
        }

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(llmConfig.getDeepseekApiKey());

        var request = new HttpEntity<>(body, headers);
        var response = restTemplate.postForEntity(url, request, Map.class);
        var respBody = response.getBody();
        if (respBody == null) return null;

        var choices = (List<Map<String, Object>>) respBody.get("choices");
        if (choices == null || choices.isEmpty()) return null;

        var message = (Map<String, Object>) choices.get(0).get("message");
        var toolCalls = (List<Map<String, Object>>) message.get("tool_calls");

        if (toolCalls != null && !toolCalls.isEmpty()) {
            log.info("DeepSeek tool calls: {}", toolCalls.size());
            messages.add(message);

            for (var tc : toolCalls) {
                var function = (Map<String, Object>) tc.get("function");
                String name = (String) function.get("name");
                String rawArgs = (String) function.get("arguments");
                String toolCallId = (String) tc.get("id");
                if (toolCallId == null) toolCallId = "call_" + name;

                Map<String, Object> args = parseSimpleJson(rawArgs);
                var result = toolRegistry.executeTool(name, args);

                Map<String, Object> toolMsg = new LinkedHashMap<>();
                toolMsg.put("role", "tool");
                toolMsg.put("tool_call_id", toolCallId);
                toolMsg.put("content", truncateToolResult(result.getMessage()));
                messages.add(toolMsg);
            }

            return callDeepSeekWithTools(messages, round + 1);
        }

        String content = (String) message.get("content");
        log.info("DeepSeek response: '{}'", truncate(content, 60));
        return content;
    }

    /**
     * 截断工具结果 — 参考 HiKid 策略，单次工具结果不超过 1500 字符
     */
    private String truncateToolResult(String result) {
        if (result == null) return "";
        if (result.length() <= 1500) return result;
        // 保留开头 800 字 + 结尾 600 字，中间省略
        return result.substring(0, 800) + "\n...(省略" +
                (result.length() - 1400) + "字)...\n" +
                result.substring(result.length() - 600);
    }

    private String truncate(String s, int max) {
        return s == null ? "null" : (s.length() > max ? s.substring(0, max) + "..." : s);
    }

    /** 调用 Ollama */
    @SuppressWarnings("unchecked")
    private String callOllama(List<Map<String, Object>> messages) {
        log.info("Ollama chat (model: {}), messages={}", llmConfig.getOllamaModel(), messages.size());

        var body = new LinkedHashMap<String, Object>();
        body.put("model", llmConfig.getOllamaModel());
        body.put("messages", messages);
        body.put("stream", false);
        body.put("options", Map.of("temperature", 0.0));

        if (toolRegistry.hasTools()) {
            body.put("tools", toolRegistry.getToolDefinitions());
        }

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var request = new HttpEntity<>(body, headers);

        var response = restTemplate.postForEntity(
                llmConfig.getOllamaUrl() + "/api/chat", request, Map.class);
        var respBody = response.getBody();

        if (respBody == null) return null;

        var message = (Map<String, Object>) respBody.get("message");
        var toolCalls = (List<Map<String, Object>>) message.get("tool_calls");

        if (toolCalls != null && !toolCalls.isEmpty()) {
            messages.add(message);
            for (var tc : toolCalls) {
                var func = (Map<String, Object>) tc.get("function");
                String name = (String) func.get("name");
                String rawArgs = (String) func.get("arguments");
                Map<String, Object> args = parseSimpleJson(rawArgs);

                ToolResult result = toolRegistry.executeTool(name, args);
                Map<String, Object> toolMsg = new LinkedHashMap<>();
                toolMsg.put("role", "tool");
                toolMsg.put("content", result.getMessage());
                messages.add(toolMsg);
            }
            return callOllama(messages);
        }

        return message != null ? (String) message.get("content") : null;
    }

    /** 构建 messages 数组 */
    private List<Map<String, Object>> buildMessages(String systemPrompt, List<ChatMessage> history, String profileDesc) {
        var messages = new ArrayList<Map<String, Object>>();

        // 孩子档案作为独立 system 消息（不被截断）
        if (profileDesc != null && !profileDesc.isBlank()) {
            messages.add(Map.of("role", "system", "content",
                    "【孩子的档案】" + profileDesc
                    + " - 根据孩子的性格和喜好来调整你的语气和教学内容。"));
        }

        messages.add(Map.of("role", "system", "content", systemPrompt));

        // 最近对话摘要
        if (history.size() >= 2) {
            var lastUser = history.stream().filter(m -> "user".equals(m.getRole())).reduce((a, b) -> b).orElse(null);
            var lastAi = history.stream().filter(m -> "assistant".equals(m.getRole())).reduce((a, b) -> b).orElse(null);
            if (lastUser != null && lastAi != null) {
                String ctx = "【最近对话】\n孩子: " + lastUser.getContent()
                        + "\n小智: " + lastAi.getContent().substring(0, Math.min(60, lastAi.getContent().length())) + "...\n";
                messages.add(Map.of("role", "system", "content", ctx));
            }
        }

        for (var msg : history) {
            messages.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
        }
        return messages;
    }

    private Map<String, Object> parseSimpleJson(String json) {
        Map<String, Object> result = new HashMap<>();
        if (json == null || json.isBlank()) return result;
        try {
            String s = json.trim();
            if (s.startsWith("{")) s = s.substring(1);
            if (s.endsWith("}")) s = s.substring(0, s.length() - 1);
            int i = 0;
            while (i < s.length()) {
                int keyStart = s.indexOf('"', i);
                if (keyStart < 0) break;
                int keyEnd = s.indexOf('"', keyStart + 1);
                if (keyEnd < 0) break;
                String key = s.substring(keyStart + 1, keyEnd);
                int colon = s.indexOf(':', keyEnd + 1);
                if (colon < 0) break;
                int valStart = s.indexOf('"', colon + 1);
                if (valStart < 0) {
                    int end = s.indexOf(',', colon + 1);
                    if (end < 0) end = s.length();
                    result.put(key, s.substring(colon + 1, end).trim());
                    i = end + 1; continue;
                }
                int valEnd = s.indexOf('"', valStart + 1);
                if (valEnd < 0) break;
                result.put(key, s.substring(valStart + 1, valEnd));
                i = valEnd + 1;
            }
        } catch (Exception e) {
            log.warn("Parse JSON failed: {}", e.getMessage());
        }
        return result;
    }

    public String getModelSource() {
        return "deepseek".equals(llmConfig.getStrategy()) ? "deepseek" : "ollama";
    }
}
