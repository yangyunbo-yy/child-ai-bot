package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 混合知识存储 — 支持向量搜索 + 关键词搜索
 * <p>
 * 默认实现，当 rag.vector-store=memory 或未配置时生效。
 */
@Slf4j
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "rag.vector-store", havingValue = "memory", matchIfMissing = true)
public class InMemoryVectorStore implements VectorStore {

    private final Map<String, float[]> vectors = new ConcurrentHashMap<>();
    private final Map<String, KnowledgeEntry> entries = new ConcurrentHashMap<>();

    /** 存储条目 + 向量 */
    public void store(KnowledgeEntry entry, float[] embedding) {
        entries.put(entry.getId(), entry);
        vectors.put(entry.getId(), embedding);
    }

    /** 仅存条目（无向量） */
    public void store(KnowledgeEntry entry) {
        entries.put(entry.getId(), entry);
    }

    /** 批量存储（带向量） */
    public void storeAll(List<KnowledgeEntry> entryList, List<float[]> embeddings) {
        for (int i = 0; i < entryList.size(); i++) {
            if (i < embeddings.size()) {
                store(entryList.get(i), embeddings.get(i));
            } else {
                store(entryList.get(i));
            }
        }
        log.info("Stored {} entries (total={})", entryList.size(), size());
    }

    /** 批量存储（无向量） */
    public void storeAll(List<KnowledgeEntry> entryList) {
        for (var e : entryList) store(e);
    }

    /** 向量搜索 top-K */
    public List<ScoredResult> search(float[] queryVector, int topK, String ageGroup) {
        int ageLow = 0, ageHigh = 99;
        if ("2-4".equals(ageGroup)) { ageLow = 2; ageHigh = 4; }
        if ("5-7".equals(ageGroup)) { ageLow = 5; ageHigh = 7; }

        final int lo = ageLow, hi = ageHigh;
        return entries.values().stream()
                .filter(e -> e.getAgeMin() <= hi && e.getAgeMax() >= lo)
                .map(e -> {
                    float[] v = vectors.get(e.getId());
                    double score = v != null ? cosineSimilarity(queryVector, v) : 0;
                    return new VectorStore.ScoredResult(e, score);
                })
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(topK)
                .collect(Collectors.toList());
    }

    public void delete(String entryId) {
        vectors.remove(entryId);
        entries.remove(entryId);
    }

    public int size() { return entries.size(); }

    public List<KnowledgeEntry> getAllEntries() { return List.copyOf(entries.values()); }

    public Optional<KnowledgeEntry> getEntry(String entryId) {
        return Optional.ofNullable(entries.get(entryId));
    }

    public void clear() {
        vectors.clear();
        entries.clear();
    }

    private double cosineSimilarity(float[] a, float[] b) {
        double dot = 0, normA = 0, normB = 0;
        int len = Math.min(a.length, b.length);
        for (int i = 0; i < len; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0 ? 0 : dot / denom;
    }

}

// 兼容：注入 VectorStore 接口时也能拿到 InMemoryVectorStore
// 使用条件: rag.vector-store=memory 或未配置（默认）
