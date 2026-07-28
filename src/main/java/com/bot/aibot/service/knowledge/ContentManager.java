package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 知识内容管理 — 增删改查（不依赖嵌入模型）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentManager {

    private final InMemoryVectorStore vectorStore;

    /**
     * 添加单条知识
     */
    public KnowledgeEntry addEntry(KnowledgeEntry entry) {
        if (entry.getId() == null || entry.getId().isBlank()) {
            entry.setId(UUID.randomUUID().toString());
        }
        vectorStore.store(entry);
        log.info("Added knowledge: id={} topic={}", entry.getId(), entry.getTopic());
        return entry;
    }

    /**
     * 批量添加
     */
    public List<KnowledgeEntry> addEntries(List<KnowledgeEntry> entries) {
        entries.forEach(e -> {
            if (e.getId() == null || e.getId().isBlank()) {
                e.setId(UUID.randomUUID().toString());
            }
        });
        vectorStore.storeAll(entries);
        log.info("Batch added {} knowledge entries", entries.size());
        return entries;
    }

    /**
     * 删除
     */
    public boolean deleteEntry(String entryId) {
        vectorStore.delete(entryId);
        return true;
    }

    /**
     * 获取所有
     */
    public List<KnowledgeEntry> getAllEntries() {
        return vectorStore.getAllEntries();
    }

    /**
     * 按 ID 获取
     */
    public Optional<KnowledgeEntry> getEntry(String entryId) {
        return vectorStore.getEntry(entryId);
    }

    /**
     * 按关键词搜索（文本过滤）
     */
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

    /**
     * 总数
     */
    public int count() {
        return vectorStore.size();
    }
}
