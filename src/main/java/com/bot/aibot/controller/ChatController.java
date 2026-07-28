package com.bot.aibot.controller;

import com.bot.aibot.model.ChatRequest;
import com.bot.aibot.model.ChatResponse;
import com.bot.aibot.service.chat.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 对话接口
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 文本对话
     * <p>
     * 发送文本消息，返回 AI 回复。
     */
    @PostMapping(value = "/text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        log.info("POST /api/v1/chat/text: {}", request);
        ChatResponse response = chatService.processTextChat(request);
        return ResponseEntity.ok(response);
    }

    /**
     * 语音对话（文本版 — App 先做 ASR 再调用此接口）
     * <p>
     * 简化版：App 端先完成语音识别，再作为文本发送。
     */
    @PostMapping("/voice")
    public ResponseEntity<ChatResponse> voiceChat(@RequestBody ChatRequest request) {
        log.info("POST /api/v1/chat/voice: text='{}'", request.getText());
        ChatResponse response = chatService.processVoiceChat(
                request.getText(),
                request.getAgeGroup(),
                request.getSessionId()
        );
        return ResponseEntity.ok(response);
    }

    /**
     * 主动引导检查
     * <p>
     * App 定期调用此接口，当孩子 30 秒未说话时返回主动引导消息。
     * 返回 proactive=true 表示需要 AI 主动说话。
     */
    @GetMapping("/proactive")
    public ResponseEntity<ChatResponse> checkProactive(
            @RequestParam("sessionId") String sessionId,
            @RequestParam(value = "ageGroup", defaultValue = "5-7") String ageGroup) {

        ChatResponse response = chatService.checkProactive(sessionId, ageGroup);
        return ResponseEntity.ok(response);
    }

    /**
     * 会话状态检查
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status(
            @RequestParam("sessionId") String sessionId) {
        return ResponseEntity.ok(chatService.getSessionStatus(sessionId));
    }

    /**
     * 语音打断 — 发送此请求中断当前正在播报的 TTS
     */
    @PostMapping("/interrupt")
    public ResponseEntity<Map<String, String>> interrupt(@RequestBody Map<String, String> body) {
        String sessionId = body.getOrDefault("sessionId", "");
        chatService.interrupt(sessionId);
        return ResponseEntity.ok(Map.of("status", "interrupted"));
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
