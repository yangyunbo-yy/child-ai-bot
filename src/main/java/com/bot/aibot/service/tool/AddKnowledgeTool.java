package com.bot.aibot.service.tool;

import com.bot.aibot.model.KnowledgeEntry;
import com.bot.aibot.service.knowledge.ContentManager;
import com.bot.aibot.service.knowledge.VaultKnowledgeLoader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 添加知识 MCP 工具 — LLM 可调用此工具把新知识写入 Obsidian Vault
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AddKnowledgeTool implements ChatTool {

    private final VaultKnowledgeLoader vaultLoader;
    private final ContentManager contentManager;

    @Override public String getName() { return "add_knowledge"; }

    @Override
    public String getDescription() {
        return "向知识库添加新内容。当孩子问了一个知识库里没有的问题，而你知道答案时，"
             + "调用此工具将新知识保存下来。topic 可选值: VOCABULARY/ENCYCLOPEDIA/DAILY_LIFE。"
             + "subTopic 如 ANIMALS/COLORS/NUMBERS/FOOD/BODY/NATURE/PLANTS/MANNERS/HYGIENE/SAFETY。";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("contentZh", Map.of("type", "string", "description", "中文知识内容"));
        props.put("contentEn", Map.of("type", "string", "description", "英文知识内容"));
        props.put("topic", Map.of("type", "string", "description", "分类: VOCABULARY/ENCYCLOPEDIA/DAILY_LIFE"));
        props.put("subTopic", Map.of("type", "string", "description", "子分类如 ANIMALS/COLORS/NATURE 等"));
        props.put("ageMin", Map.of("type", "integer", "description", "最小适用年龄，默认 2"));
        props.put("ageMax", Map.of("type", "integer", "description", "最大适用年龄，默认 7"));
        props.put("tags", Map.of("type", "array", "items", Map.of("type", "string"),
                "description", "标签列表如 [dog,animal,pets]"));

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", props);
        schema.put("required", List.of("contentZh", "topic", "subTopic"));
        return schema;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ToolResult execute(Map<String, Object> arguments) {
        try {
            String contentZh = get(arguments, "contentZh", "");
            String contentEn = get(arguments, "contentEn", "");
            String topic = get(arguments, "topic", "ENCYCLOPEDIA");
            String subTopic = get(arguments, "subTopic", "");
            int ageMin = getInt(arguments, "ageMin", 2);
            int ageMax = getInt(arguments, "ageMax", 7);
            var tags = (List<String>) arguments.getOrDefault("tags", List.of());

            var entry = KnowledgeEntry.builder()
                    .id(UUID.randomUUID().toString())
                    .topic(topic).subTopic(subTopic)
                    .ageMin(ageMin).ageMax(ageMax)
                    .difficulty("AUTO")
                    .contentZh(contentZh).contentEn(contentEn)
                    .tags(tags)
                    .combinedContent("【" + subTopic + "】" +
                            contentZh.substring(0, Math.min(200, contentZh.length())) + " " +
                            contentEn.substring(0, Math.min(100, contentEn.length())))
                    .build();

            // 同时写入 vault 文件和向量库（内存/Redis）
            vaultLoader.addKnowledge(entry);
            contentManager.addEntry(entry);
            log.info("Knowledge added via MCP: topic={} subTopic={}", topic, subTopic);

            return ToolResult.builder().success(true)
                    .message("知识已添加到知识库: " + subTopic + " - " + contentZh.substring(0, Math.min(30, contentZh.length())))
                    .build();

        } catch (Exception e) {
            return ToolResult.builder().success(false).message("添加失败：" + e.getMessage()).build();
        }
    }

    private String get(Map<String, Object> m, String key, String def) {
        Object v = m.get(key);
        return v != null ? v.toString() : def;
    }

    private int getInt(Map<String, Object> m, String key, int def) {
        try { return Integer.parseInt(get(m, key, String.valueOf(def))); }
        catch (Exception e) { return def; }
    }
}
