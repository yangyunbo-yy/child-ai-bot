package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 向量存储接口 — 支持内存 / Redis 两种实现
 */
public interface VectorStore {

    /** 存储单条带向量的条目 */
    void store(KnowledgeEntry entry, float[] embedding);

    /** 存储单条无向量条目（仅关键词搜索） */
    void store(KnowledgeEntry entry);

    /** 批量存储（带向量） */
    void storeAll(List<KnowledgeEntry> entryList, List<float[]> embeddings);

    /** 批量存储（无向量） */
    void storeAll(List<KnowledgeEntry> entryList);

    /** 向量搜索 top-K，按年龄过滤 */
    List<ScoredResult> search(float[] queryVector, int topK, String ageGroup);

    /** 获取所有条目 */
    List<KnowledgeEntry> getAllEntries();

    /** 删除条目 */
    void delete(String entryId);

    /** 条目总数 */
    int size();

    /** 清空 */
    void clear();

    /** 按 ID 获取单条（可选） */
    java.util.Optional<KnowledgeEntry> getEntry(String entryId);

    @Data
    @AllArgsConstructor
    class ScoredResult {
        private KnowledgeEntry entry;
        private double score;
    }
}
