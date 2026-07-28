package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存知识存储（原向量存储简化为纯条目存储）
 * <p>
 * 后续如需向量搜索，可重新启用 EmbeddingService + cosine similarity。
 */
@Slf4j
@Service
public class InMemoryVectorStore {

    /** entryId → 知识条目 */
    private final Map<String, KnowledgeEntry> entries = new ConcurrentHashMap<>();

    /**
     * 存储一条知识
     */
    public void store(KnowledgeEntry entry) {
        entries.put(entry.getId(), entry);
    }

    /**
     * 批量存储
     */
    public void storeAll(List<KnowledgeEntry> entryList) {
        for (var e : entryList) {
            entries.put(e.getId(), e);
        }
        log.info("Stored {} entries (total={})", entryList.size(), size());
    }

    /**
     * 删除
     */
    public void delete(String entryId) {
        entries.remove(entryId);
    }

    /**
     * 总数
     */
    public int size() {
        return entries.size();
    }

    /**
     * 获取所有
     */
    public List<KnowledgeEntry> getAllEntries() {
        return List.copyOf(entries.values());
    }

    /**
     * 按 ID 获取
     */
    public Optional<KnowledgeEntry> getEntry(String entryId) {
        return Optional.ofNullable(entries.get(entryId));
    }

    /**
     * 清空
     */
    public void clear() {
        entries.clear();
        log.info("Store cleared");
    }
}
