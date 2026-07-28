package com.bot.aibot.service.knowledge;

import com.bot.aibot.config.RagConfig;
import com.bot.aibot.model.KnowledgeEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * RAG 检索服务 — 从知识库中查找相关内容，格式化为 LLM 上下文
 * <p>
 * 使用关键词匹配而非向量嵌入（不依赖 Ollama 嵌入 API），
 * 对小型知识库（~60条）效果相同且更可靠。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final InMemoryVectorStore vectorStore;
    private final VaultKnowledgeLoader vaultLoader;
    private final RagConfig ragConfig;

    private static final int MAX_CONTEXT_LENGTH = 1500;

    /**
     * 对用户查询进行 RAG 检索，返回格式化的上下文文本
     *
     * @param query    用户输入文本
     * @param ageGroup 年龄段 "2-4" / "5-7"
     * @return 格式化的上下文字符串，无结果时返回空串
     */
    public String retrieveContext(String query, String ageGroup) {
        if (vectorStore.size() == 0) {
            log.debug("Vector store empty, skipping RAG");
            return "";
        }

        // 提取查询关键词
        List<String> keywords = extractKeywords(query);
        if (keywords.isEmpty()) {
            log.debug("No keywords extracted from query: {}", query);
            return "";
        }

        // 按关键词匹配并打分
        int ageLow = 0, ageHigh = 99;
        if ("2-4".equals(ageGroup)) { ageLow = 2; ageHigh = 4; }
        if ("5-7".equals(ageGroup)) { ageLow = 5; ageHigh = 7; }

        final int finalAgeLow = ageLow, finalAgeHigh = ageHigh;

        List<ScoredEntry> scored = vectorStore.getAllEntries().stream()
                .filter(e -> e.getAgeMin() <= finalAgeHigh && e.getAgeMax() >= finalAgeLow)
                .map(e -> new ScoredEntry(e, scoreEntry(e, keywords)))
                .filter(s -> s.score > 0)
                .sorted((a, b) -> Double.compare(b.score, a.score))
                .limit(ragConfig.getTopK())
                .toList();

        if (scored.isEmpty()) {
            log.debug("No matching knowledge for query: {}", query);
            return "";
        }

        String context = formatContext(scored);
        log.info("RAG retrieved {} results for: '{}': '{}'", scored.size(),
                query.substring(0, Math.min(30, query.length())),context);
        return context;
    }

    /**
     * 从查询中提取关键词（智能分词，支持中文）
     */
    private List<String> extractKeywords(String query) {
        if (query == null || query.isBlank()) return List.of();

        String q = query.toLowerCase().trim();
        List<String> result = new ArrayList<>();

        // 1. 原句整体作为关键词（匹配完整问句）
        result.add(q);

        // 2. 按标点符号拆分
        String[] parts = q.split("[？?，,。.!！、：:；;\\s]+");
        for (String p : parts) {
            if (!p.isBlank()) result.add(p.trim());
        }

        // 3. 按中文虚词拆分（的、了、是、在、有、和、就、都、而、及、与、着、要）
        for (String p : parts) {
            String[] sub = p.split("[的的了是在有和就都而及与着要把会对可以怎么为什么多少怎样哪啥]");
            for (String s : sub) {
                s = s.trim();
                if (s.length() >= 2) result.add(s);  // 至少2个字才有意义
            }
        }

        // 4. 提取所有英文单词
        var enMatcher = java.util.regex.Pattern.compile("[a-z]+").matcher(q);
        while (enMatcher.find()) {
            String word = enMatcher.group();
            if (word.length() >= 2) result.add(word);
        }

        return result.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 计算条目与关键词的匹配分数（全文 + 关键词加权）
     */
    private double scoreEntry(KnowledgeEntry entry, List<String> keywords) {
        double score = 0;
        String searchText = (
                entry.getCombinedContent() + " " +
                String.join(" ", entry.getTags()) + " " +
                entry.getTopic() + " " + entry.getSubTopic() + " " +
                (entry.getContentZh() != null ? entry.getContentZh() : "") + " " +
                (entry.getContentEn() != null ? entry.getContentEn() : "")
        ).toLowerCase();

        for (String kw : keywords) {
            if (kw.length() < 2) continue;  // 单字不匹配

            // 全文子串匹配（最高权重 — 能匹配"苹果"、"红色"等）
            if (searchText.contains(kw)) {
                // 原句整体命中 → 最高分
                boolean isFullQuery = keywords.indexOf(kw) == 0;
                score += isFullQuery ? 5.0 : 2.0;

                // 标签命中加分
                boolean inTags = entry.getTags().stream().anyMatch(t -> t.contains(kw));
                if (inTags) score += 2.0;

                // 主题/子主题命中加分
                if (entry.getTopic().toLowerCase().contains(kw)) score += 1.0;
                if (entry.getSubTopic().toLowerCase().contains(kw)) score += 1.0;
            } else {
                // 部分匹配：关键词中的每个字是否出现在条目中
                int charHits = 0;
                for (char c : kw.toCharArray()) {
                    if (searchText.indexOf(c) >= 0) charHits++;
                }
                if (charHits >= kw.length() * 0.6 && kw.length() >= 3) {
                    score += 0.5;  // 部分匹配，低权重
                }
            }
        }

        return score;
    }

    /**
     * 格式化为 LLM 友好的上下文
     */
    private String formatContext(List<ScoredEntry> scored) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n【相关知识】\n");

        for (var s : scored) {
            KnowledgeEntry e = s.entry;
            sb.append("- [").append(e.getSubTopic()).append("] ")
              .append(e.getCombinedContent()).append("\n");
            if (e.getExampleSentence() != null) {
                sb.append("  例句：").append(e.getExampleSentence()).append("\n");
            }
            if (sb.length() > MAX_CONTEXT_LENGTH) break;
        }

        return sb.toString();
    }

    public boolean isReady() {
        return vectorStore.size() > 0;
    }

    private record ScoredEntry(KnowledgeEntry entry, double score) {}
}
