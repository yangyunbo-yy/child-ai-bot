package com.bot.aibot.controller;

import com.bot.aibot.model.ConversationRecord;
import com.bot.aibot.service.learning.ConversationHistoryStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 会话历史查询接口（家长用）
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/history")
@RequiredArgsConstructor
public class HistoryController {

    private final ConversationHistoryStore historyStore;

    /** 按 sessionId 查 */
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<List<ConversationRecord>> bySession(@PathVariable String sessionId) {
        return ResponseEntity.ok(historyStore.findBySessionId(sessionId));
    }

    /** 按日期查 */
    @GetMapping("/date/{date}")
    public ResponseEntity<List<ConversationRecord>> byDate(@PathVariable String date) {
        try {
            LocalDate d = LocalDate.parse(date);
            return ResponseEntity.ok(historyStore.findByDate(d));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /** 搜索关键词 */
    @GetMapping("/search")
    public ResponseEntity<List<ConversationRecord>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(historyStore.searchByKeyword(q, limit));
    }

    /** 最近对话 */
    @GetMapping("/recent")
    public ResponseEntity<List<ConversationRecord>> recent(
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(historyStore.getRecent(limit));
    }

    /** 所有 session 列表 */
    @GetMapping("/sessions")
    public ResponseEntity<Map<String, Object>> sessions() {
        var ids = historyStore.getAllSessionIds();
        return ResponseEntity.ok(Map.of(
                "total", ids.size(),
                "sessions", ids
        ));
    }
}
