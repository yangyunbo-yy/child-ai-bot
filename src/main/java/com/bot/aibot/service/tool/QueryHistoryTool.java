package com.bot.aibot.service.tool;

import com.bot.aibot.model.ConversationRecord;
import com.bot.aibot.service.learning.ChildProfileStore;
import com.bot.aibot.service.learning.ConversationHistoryStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 查询历史对话工具
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QueryHistoryTool implements ChatTool {

    private final ConversationHistoryStore historyStore;
    private final ChildProfileStore childProfileStore;

    @Override
    public String getName() { return "query_history"; }

    @Override
    public String getDescription() {
        return "查询孩子的历史对话记录和学习内容，可按日期或关键词搜索。"
             + "当孩子问昨天学了什么、之前学过什么、我们学过XX吗、我喜欢什么等问题时调用。";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        Map<String, Object> props = new LinkedHashMap<>();

        Map<String, Object> childId = new LinkedHashMap<>();
        childId.put("type", "string");
        childId.put("description", "孩子的内部ID（从对话上下文中获取），如果不知道则传空字符串");
        props.put("childId", childId);

        Map<String, Object> name = new LinkedHashMap<>();
        name.put("type", "string");
        name.put("description", "孩子名字，如'小明'。如果知道名字则传此值，不知道则传空");
        props.put("name", name);

        Map<String, Object> date = new LinkedHashMap<>();
        date.put("type", "string");
        date.put("description", "日期如 'yesterday'、'today' 或 '2026-07-24'，默认 today");
        props.put("date", date);

        Map<String, Object> keyword = new LinkedHashMap<>();
        keyword.put("type", "string");
        keyword.put("description", "搜索关键词（可选），如 'apple'、'颜色'、'狗'、'猫'");
        props.put("keyword", keyword);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", props);
        schema.put("required", List.of());
        return schema;
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        try {
            String childId = (String) arguments.getOrDefault("childId", "");
            String childName = (String) arguments.getOrDefault("name", "");
            String dateStr = (String) arguments.getOrDefault("date", "today");
            String keyword = (String) arguments.get("keyword");

            // 如果没有 childId 但有名字，按名字查找
            if ((childId == null || childId.isBlank()) && childName != null && !childName.isBlank()) {
                var profile = childProfileStore.findByName(childName);
                if (profile.isPresent()) {
                    childId = profile.get().getChildId();
                    log.info("Resolved name '{}' to childId={}", childName, childId);
                }
            }

            // 如果还是没有 childId，直接按日期 + 关键字查所有记录
            LocalDate targetDate = parseDate(dateStr);
            if (targetDate == null) {
                return ToolResult.builder().success(false)
                        .message("日期格式不对，请用 'yesterday'、'today' 或 'YYYY-MM-DD'").build();
            }

            List<ConversationRecord> records;
            if (childId != null && !childId.isBlank()) {
                records = historyStore.findByChildId(childId);
            } else {
                records = historyStore.findByDate(targetDate);
            }

            // 按日期过滤
            if (childId != null && !childId.isBlank()) {
                final LocalDate d = targetDate;
                records = records.stream()
                        .filter(r -> {
                            LocalDate rd = java.time.Instant.ofEpochMilli(r.getTimestamp())
                                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                            return rd.equals(d);
                        })
                        .collect(Collectors.toList());
            }

            // 关键词过滤
            if (keyword != null && !keyword.isBlank()) {
                String kw = keyword.toLowerCase();
                records = records.stream()
                        .filter(r -> r.getContent() != null && r.getContent().toLowerCase().contains(kw))
                        .collect(Collectors.toList());
            }

            if (records.isEmpty()) {
                return ToolResult.builder().success(true)
                        .message(dateStr + "没有找到相关对话记录。").data(List.of()).build();
            }

            // 格式化
            StringBuilder sb = new StringBuilder();
            sb.append("以下是").append(targetDate).append("的对话记录：\n");
            for (var r : records) {
                String who = "user".equals(r.getRole()) ? "孩子" : "小智";
                String c = r.getContent();
                if (c.length() > 100) c = c.substring(0, 100) + "...";
                sb.append(who).append(": ").append(c).append("\n");
            }

            // 提取学到的内容
            var learnedWords = extractLearnedWords(records);
            if (!learnedWords.isEmpty()) {
                sb.append("\n涉及的知识点：").append(String.join("、", learnedWords));
            }
            sb.append("\n共").append(records.size()).append("条消息。");

            return ToolResult.builder().success(true).message(sb.toString()).data(records).build();

        } catch (Exception e) {
            log.error("Tool query_history failed: {}", e.getMessage());
            return ToolResult.builder().success(false).message("查询出错：" + e.getMessage()).build();
        }
    }

    private List<String> extractLearnedWords(List<ConversationRecord> records) {
        var words = new ArrayList<String>();
        for (var r : records) {
            if (!"assistant".equals(r.getRole())) continue;
            String c = r.getContent().toLowerCase();
            if (c.contains("apple") || c.contains("苹果")) words.add("apple");
            if (c.contains("dog") || c.contains("狗")) words.add("dog");
            if (c.contains("cat") || c.contains("猫")) words.add("cat");
            if (c.contains("red") || c.contains("红色")) words.add("red");
            if (c.contains("blue") || c.contains("蓝色")) words.add("blue");
            if (c.contains("fish") || c.contains("鱼")) words.add("fish");
            if (c.contains("bird") || c.contains("鸟")) words.add("bird");
            if (c.contains("rabbit") || c.contains("兔子")) words.add("rabbit");
        }
        return words.stream().distinct().collect(Collectors.toList());
    }

    private String sessionIdForRange(LocalDate date) {
        // 简化：用日期范围的记录，不过滤 sessionId
        return "";
    }

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return LocalDate.now();
        return switch (dateStr.toLowerCase()) {
            case "today" -> LocalDate.now();
            case "yesterday" -> LocalDate.now().minusDays(1);
            case "tomorrow" -> LocalDate.now().plusDays(1);
            default -> {
                try { yield LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE); }
                catch (Exception e) { yield null; }
            }
        };
    }
}
