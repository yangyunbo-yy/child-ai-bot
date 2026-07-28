package com.bot.aibot.controller;

import com.bot.aibot.model.KnowledgeEntry;
import com.bot.aibot.service.knowledge.ContentManager;
import com.bot.aibot.service.knowledge.RagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识库管理接口
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final ContentManager contentManager;
    private final RagService ragService;

    /** 列出所有知识条目（支持过滤） */
    @GetMapping
    public ResponseEntity<List<KnowledgeEntry>> listAll(
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String ageGroup,
            @RequestParam(required = false) String keyword) {
        var results = contentManager.searchByKeyword(keyword, topic, ageGroup);
        return ResponseEntity.ok(results);
    }

    /** 获取单条 */
    @GetMapping("/{id}")
    public ResponseEntity<KnowledgeEntry> getById(@PathVariable String id) {
        return contentManager.getEntry(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** 添加单条 */
    @PostMapping
    public ResponseEntity<KnowledgeEntry> addEntry(@RequestBody KnowledgeEntry entry) {
        var saved = contentManager.addEntry(entry);
        return ResponseEntity.ok(saved);
    }

    /** 批量添加 */
    @PostMapping("/batch")
    public ResponseEntity<List<KnowledgeEntry>> addEntries(@RequestBody List<KnowledgeEntry> entries) {
        var saved = contentManager.addEntries(entries);
        return ResponseEntity.ok(saved);
    }

    /** 删除 */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEntry(@PathVariable String id) {
        contentManager.deleteEntry(id);
        return ResponseEntity.noContent().build();
    }

    /** 知识库统计 */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(Map.of(
                "totalEntries", contentManager.count(),
                "ragReady", ragService.isReady()
        ));
    }
}
