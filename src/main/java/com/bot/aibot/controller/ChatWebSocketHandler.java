package com.bot.aibot.controller;

import com.bot.aibot.model.ChatRequest;
import com.bot.aibot.service.chat.ChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * WebSocket 长连接对话处理器
 * <p>
 * 连接: ws://host:8080/ws/chat
 * 发送: {"text":"你好","sessionId":"xxx","childId":"xxx","ageGroup":"5-7"}
 * 接收: {"reply":"你好呀！","emotion":"happy","done":true}
 */
@Slf4j
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChatService chatService;

    public ChatWebSocketHandler(ChatService chatService) {
        this.chatService = chatService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("WebSocket connected: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession ws, TextMessage message) {
        try {
            String payload = message.getPayload();
            log.debug("WS recv: {}", payload);

            String text = extract(payload, "text");
            String sessionId = extract(payload, "sessionId");
            String childId = extract(payload, "childId");
            String ageGroup = extract(payload, "ageGroup");
            String mode = extract(payload, "mode");

            if (sessionId == null) sessionId = ws.getId();
            if (ageGroup == null) ageGroup = "5-7";
            if (text == null || text.isBlank()) {
                send(ws, "error", "text is required"); return;
            }

            var req = ChatRequest.builder()
                    .text(text).ageGroup(ageGroup)
                    .sessionId(sessionId).childId(childId)
                    .mode(mode)
                    .build();
            var resp = chatService.processTextChat(req);

            send(ws, "reply", resp.getReply(), "emotion", resp.getEmotion(), "done", "true");

        } catch (Exception e) {
            log.error("WS error: {}", e.getMessage());
            send(ws, "error", e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("WebSocket closed: {}", session.getId());
    }

    // ─── 简易 JSON 工具 ───

    private String extract(String json, String key) {
        if (json == null || key == null) return null;
        // 找 "key":
        String search = "\"" + key + "\":";
        int start = json.indexOf(search);
        if (start < 0) return null;

        int valStart = start + search.length();
        if (valStart >= json.length()) return null;

        char c = json.charAt(valStart);
        // 跳过空白
        while (valStart < json.length() && json.charAt(valStart) == ' ') valStart++;

        if (valStart >= json.length()) return null;
        c = json.charAt(valStart);

        if (c == '"') {
            // 字符串值: "value"
            valStart++; // 跳过开头的 "
            int end = valStart;
            boolean escaped = false;
            while (end < json.length()) {
                char ch = json.charAt(end);
                if (escaped) { escaped = false; end++; continue; }
                if (ch == '\\') { escaped = true; end++; continue; }
                if (ch == '"') break;
                end++;
            }
            return json.substring(valStart, end);
        } else if (c == '{' || c == '[') {
            // 对象或数组 - 找匹配的结束符
            char close = c == '{' ? '}' : ']';
            int depth = 1;
            int end = valStart + 1;
            boolean inStr = false;
            while (end < json.length() && depth > 0) {
                char ch = json.charAt(end);
                if (ch == '"' && (end == 0 || json.charAt(end-1) != '\\')) inStr = !inStr;
                if (!inStr) {
                    if (ch == c) depth++;
                    if (ch == close) depth--;
                }
                end++;
            }
            return json.substring(valStart, end);
        } else {
            // 数字或布尔值: 直到遇到 , 或 } 或 ]
            int end = valStart;
            while (end < json.length()) {
                char ch = json.charAt(end);
                if (ch == ',' || ch == '}' || ch == ']') break;
                end++;
            }
            return json.substring(valStart, end).trim();
        }
    }

    private void send(WebSocketSession ws, String... kv) {
        if (!ws.isOpen()) return;
        try {
            String json = IntStream.range(0, kv.length / 2)
                    .mapToObj(i -> "\"" + esc(kv[i * 2]) + "\":\"" + esc(kv[i * 2 + 1]) + "\"")
                    .collect(Collectors.joining(",", "{", "}"));
            ws.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            log.warn("WS send fail: {}", e.getMessage());
        }
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
