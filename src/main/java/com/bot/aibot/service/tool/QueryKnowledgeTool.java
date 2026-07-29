package com.bot.aibot.service.tool;

import com.bot.aibot.service.knowledge.EmbeddingService;
import com.bot.aibot.service.knowledge.VectorStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 查询知识库 MCP 工具 — LLM 可调用此工具查找知识
 * <p>
 * 向量搜索为主（语义匹配），嵌入失败时降级为关键词匹配。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QueryKnowledgeTool implements ChatTool {

    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;

    @Override public String getName() { return "query_knowledge"; }

    @Override
    public String getDescription() {
        return "查询知识库中的内容。当孩子问自然科学问题或需要查资料时使用。"
             + "参数 keyword 是搜索关键词，ageGroup 是孩子年龄段如 2-4 或 5-7。";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("keyword", Map.of("type", "string", "description", "搜索关键词如 sky blue dog"));
        props.put("ageGroup", Map.of("type", "string", "description", "孩子年龄段 2-4 或 5-7"));
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", props);
        schema.put("required", List.of("keyword"));
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        try {
            String keyword = getString(arguments, "keyword", "").toLowerCase();
            String ageGroup = getString(arguments, "ageGroup", "5-7");

            // ─── 方案1: 向量搜索（语义匹配，效果最好） ───
            var results = vectorSearch(keyword, ageGroup);

            // ─── 方案2: 向量失败 → 关键词降级 ───
            if (results.isEmpty()) {
                results = keywordSearch(keyword, ageGroup);
            }

            if (results.isEmpty()) {
                return ToolResult.builder().success(true)
                        .message("知识库中没有找到关于\"" + keyword + "\"的内容。可以用 add_knowledge 工具添加。").build();
            }

            StringBuilder sb = new StringBuilder("从知识库找到以下相关内容：\n");
            for (var e : results) {
                sb.append("- ").append(e.getCombinedContent()).append("\n");
            }
            return ToolResult.builder().success(true).message(sb.toString()).build();

        } catch (Exception e) {
            log.warn("query_knowledge failed: {}", e.getMessage());
            return ToolResult.builder().success(false).message("查询失败：" + e.getMessage()).build();
        }
    }

    /** 向量搜索（语义匹配） */
    private List<com.bot.aibot.model.KnowledgeEntry> vectorSearch(String query, String ageGroup) {
        try {
            float[] queryVec = embeddingService.embed(query);
            return vectorStore.search(queryVec, 3, ageGroup).stream()
                    .map(VectorStore.ScoredResult::getEntry)
                    .filter(e -> e.getCombinedContent() != null)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.debug("Vector search failed, fallback to keyword: {}", e.getMessage());
            return List.of();
        }
    }

    /** 关键词降级搜索（分词匹配） */
    private List<com.bot.aibot.model.KnowledgeEntry> keywordSearch(String keyword, String ageGroup) {
        int ageMin = "2-4".equals(ageGroup) ? 2 : 5;
        int ageMax = "2-4".equals(ageGroup) ? 4 : 7;
        String[] keywords = keyword.split("\\s+");

        // 精确分词匹配：每个词都要出现
        var exact = vectorStore.getAllEntries().stream()
                .filter(e -> e.getAgeMin() <= ageMax && e.getAgeMax() >= ageMin)
                .filter(e -> {
                    String text = (e.getCombinedContent() + e.getContentZh() +
                            String.join(" ", e.getTags())).toLowerCase();
                    for (var kw : keywords) {
                        if (!text.contains(kw)) return false;
                    }
                    return true;
                })
                .limit(3)
                .collect(Collectors.toList());

        if (!exact.isEmpty()) return exact;

        // 松匹配：过半关键词出现就算
        return vectorStore.getAllEntries().stream()
                .filter(e -> e.getAgeMin() <= ageMax && e.getAgeMax() >= ageMin)
                .filter(e -> {
                    String text = (e.getCombinedContent() + e.getContentZh() +
                            String.join(" ", e.getTags())).toLowerCase();
                    long count = Arrays.stream(keywords).filter(text::contains).count();
                    return count >= Math.max(1, keywords.length / 2);
                })
                .limit(3)
                .collect(Collectors.toList());
    }

    private String getString(Map<String, Object> m, String key, String def) {
        return m.get(key) != null ? m.get(key).toString() : def;
    }
}
