package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识内容管理 — 向量化存储 + CRUD
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentManager {

    private final VectorStore vectorStore;
    private final EmbeddingService embeddingService;

    public KnowledgeEntry addEntry(KnowledgeEntry entry) {
        if (entry.getId() == null || entry.getId().isBlank()) {
            entry.setId(UUID.randomUUID().toString());
        }
        try {
            float[] vec = embeddingService.embed(entry.getCombinedContent());
            vectorStore.store(entry, vec);
        } catch (Exception e) {
            log.debug("Embedding unavailable (OK), using keyword match: {}", e.getMessage());
            vectorStore.store(entry);
        }
        log.info("Added knowledge: id={} topic={}", entry.getId(), entry.getTopic());
        return entry;
    }

    public List<KnowledgeEntry> addEntries(List<KnowledgeEntry> entries) {
        entries.forEach(e -> {
            if (e.getId() == null || e.getId().isBlank()) e.setId(UUID.randomUUID().toString());
        });
        try {
            var texts = entries.stream().map(KnowledgeEntry::getCombinedContent).toList();
            var embeddings = embeddingService.embedBatch(texts);
            vectorStore.storeAll(entries, embeddings);
            log.info("Batch added {} entries with vectors", entries.size());
        } catch (Exception e) {
            log.debug("Batch embedding unavailable (OK), using keyword match: {}", e.getMessage());
            vectorStore.storeAll(entries);
        }
        return entries;
    }

    public boolean deleteEntry(String entryId) {
        vectorStore.delete(entryId);
        return true;
    }

    public List<KnowledgeEntry> getAllEntries() {
        return vectorStore.getAllEntries();
    }

    public Optional<KnowledgeEntry> getEntry(String entryId) {
        return vectorStore.getEntry(entryId);
    }

    public List<KnowledgeEntry> searchByKeyword(String keyword, String topic, String ageGroup) {
        final int ageLow, ageHigh;
        if ("2-4".equals(ageGroup)) { ageLow = 2; ageHigh = 4; }
        else if ("5-7".equals(ageGroup)) { ageLow = 5; ageHigh = 7; }
        else { ageLow = 0; ageHigh = 99; }

        final String kw = keyword != null ? keyword.toLowerCase() : "";
        final String topicFilter = topic;
        return vectorStore.getAllEntries().stream()
                .filter(e -> e.getAgeMin() <= ageHigh && e.getAgeMax() >= ageLow)
                .filter(e -> topicFilter == null || topicFilter.equalsIgnoreCase(e.getTopic()))
                .filter(e -> kw.isBlank() || e.getCombinedContent().toLowerCase().contains(kw)
                        || e.getTags().stream().anyMatch(t -> t.contains(kw)))
                .toList();
    }

    public int count() { return vectorStore.size(); }
}
