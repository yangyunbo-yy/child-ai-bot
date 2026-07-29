package com.bot.aibot.service.knowledge;

import com.bot.aibot.config.RagConfig;
import com.bot.aibot.model.KnowledgeEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * RAG 检索服务 — 向量搜索为主，关键词匹配为兜底
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final VectorStore vectorStore;
    private final EmbeddingService embeddingService;
    private final RagConfig ragConfig;
    private static final int MAX_CONTEXT_LENGTH = 1500;

    public String retrieveContext(String query, String ageGroup) {
        if (vectorStore.size() == 0) return "";

        int ageLow = "2-4".equals(ageGroup) ? 2 : ("5-7".equals(ageGroup) ? 5 : 0);
        int ageHigh = "2-4".equals(ageGroup) ? 4 : ("5-7".equals(ageGroup) ? 7 : 99);

        // 尝试向量搜索
        List<ScoredEntry> scored;
        try {
            float[] queryVec = embeddingService.embed(query);
            scored = vectorStore.search(queryVec, ragConfig.getTopK() * 2, ageGroup).stream()
                    .map(r -> new ScoredEntry(r.getEntry(), r.getScore()))
                    .toList();
            log.debug("Vector search returned {} results", scored.size());
        } catch (Exception e) {
            // 嵌入失败 → 降级到关键词匹配
            log.debug("Vector search failed: {}, falling back to keyword", e.getMessage());
            scored = keywordSearch(query, ageLow, ageHigh);
        }

        if (scored.isEmpty()) {
            scored = keywordSearch(query, ageLow, ageHigh);
        }

        if (scored.isEmpty()) return "";

        return formatContext(scored);
    }

    /** 关键词降级搜索 */
    private List<ScoredEntry> keywordSearch(String query, int ageLow, int ageHigh) {
        List<String> keywords = extractKeywords(query);
        return vectorStore.getAllEntries().stream()
                .filter(e -> e.getAgeMin() <= ageHigh && e.getAgeMax() >= ageLow)
                .map(e -> new ScoredEntry(e, scoreEntry(e, keywords)))
                .filter(s -> s.score > 0)
                .sorted((a, b) -> Double.compare(b.score, a.score))
                .limit(ragConfig.getTopK())
                .toList();
    }

    private List<String> extractKeywords(String query) {
        if (query == null || query.isBlank()) return List.of();
        String q = query.toLowerCase().trim();
        List<String> result = new ArrayList<>();
        result.add(q);
        for (String p : q.split("[？?，,。.!！、：:；;\\s]+")) {
            if (!p.isBlank()) result.add(p.trim());
        }
        for (String p : q.split("[的了吗是和在就都会把对可以怎么为什么多少怎样哪啥]")) {
            String s = p.trim();
            if (s.length() >= 2) result.add(s);
        }
        return result.stream().distinct().toList();
    }

    private double scoreEntry(KnowledgeEntry entry, List<String> keywords) {
        double score = 0;
        String text = (entry.getCombinedContent() + " " + String.join(" ", entry.getTags())
                + " " + entry.getTopic() + " " + entry.getSubTopic()).toLowerCase();
        for (String kw : keywords) {
            if (kw.length() < 2) continue;
            if (text.contains(kw)) {
                score += 2.0;
                if (entry.getTags().stream().anyMatch(t -> t.contains(kw))) score += 2.0;
            }
        }
        return score;
    }

    private String formatContext(List<ScoredEntry> scored) {
        StringBuilder sb = new StringBuilder("\n【相关知识】\n");
        int count = 0;
        for (var s : scored) {
            KnowledgeEntry e = s.entry;
            sb.append("- [").append(e.getSubTopic()).append("] ").append(e.getCombinedContent()).append("\n");
            if (e.getExampleSentence() != null) sb.append("  例句：").append(e.getExampleSentence()).append("\n");
            if (++count >= ragConfig.getTopK() || sb.length() > MAX_CONTEXT_LENGTH) break;
        }
        return sb.toString();
    }

    public boolean isReady() { return vectorStore.size() > 0; }

    private record ScoredEntry(KnowledgeEntry entry, double score) {}
}
