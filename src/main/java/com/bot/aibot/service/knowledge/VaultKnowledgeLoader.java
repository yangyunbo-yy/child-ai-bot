package com.bot.aibot.service.knowledge;

import com.bot.aibot.model.KnowledgeEntry;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Obsidian Vault 知识加载器
 * <p>
 * 从 data/vault/ 目录加载 markdown 文件，解析 YAML frontmatter。
 * 支持热重载，Obsidian 编辑后自动生效。
 */
@Slf4j
@Service
public class VaultKnowledgeLoader {

    @Value("${app.vault-dir:./data/vault}")
    private String vaultDir;

    private final List<KnowledgeEntry> entries = new ArrayList<>();
    private final Map<String, List<KnowledgeEntry>> entriesByFile = new LinkedHashMap<>();

    @PostConstruct
    public void init() {
        reload();
    }

    /** 重新加载整个 vault */
    public synchronized int reload() {
        entries.clear();
        entriesByFile.clear();
        Path vault = Paths.get(vaultDir);
        if (!Files.exists(vault)) return 0;

        try (var stream = Files.walk(vault)) {
            stream.filter(f -> f.toString().endsWith(".md"))
                    .sorted()
                    .forEach(this::loadFile);
        } catch (IOException e) {
            log.error("Failed to load vault: {}", e.getMessage());
        }
        log.info("Vault loaded: {} entries from {} files", entries.size(), entriesByFile.size());
        return entries.size();
    }

    /** 获取所有条目 */
    public List<KnowledgeEntry> getAll() {
        return List.copyOf(entries);
    }

    /** 获取条目数量 */
    public int size() {
        return entries.size();
    }

    /** 添加知识并写入新 md 文件 */
    public synchronized boolean addKnowledge(KnowledgeEntry entry) {
        if (entry.getId() == null) entry.setId(UUID.randomUUID().toString());
        entries.add(entry);
        writeEntryToFile(entry);
        return true;
    }

    /** 加载单个 md 文件 */
    private void loadFile(Path file) {
        try {
            String content = Files.readString(file);
            var frontmatter = parseFrontmatter(content);
            if (frontmatter.isEmpty()) return;

            String topic = getString(frontmatter, "topic", "");
            String subTopic = getString(frontmatter, "subTopic", "");
            int ageMin = getInt(frontmatter, "ageMin", 2);
            int ageMax = getInt(frontmatter, "ageMax", 7);
            String difficulty = getString(frontmatter, "difficulty", "BEGINNER");
            @SuppressWarnings("unchecked")
            var tags = (List<String>) frontmatter.getOrDefault("tags", List.of());
            String example = getString(frontmatter, "exampleSentence", "");

            // 提取正文（去除 frontmatter 后）
            String body = content.replaceAll("(?s)^---.*?---\\s*", "").trim();

            // 在 Obsidian 中可双链关联
            String filePath = file.toString().replace("\\", "/")
                    .replace(vaultDir.replace("\\", "/") + "/", "");
            String linkText = "[[" + filePath.replace(".md", "") + "]]";

            var entry = KnowledgeEntry.builder()
                    .id(UUID.randomUUID().toString())
                    .topic(topic)
                    .subTopic(subTopic)
                    .ageMin(ageMin)
                    .ageMax(ageMax)
                    .difficulty(difficulty)
                    .tags(tags)
                    .exampleSentence(example)
                    .contentZh(body)
                    .contentEn("")
                    .combinedContent("【" + subTopic + "】" + linkText + " " +
                            // 取前 300 字作为 embedding 内容（含多段标题和正文）
                            body.substring(0, Math.min(300, body.length())).replaceAll("\\*\\*|#|\\n", " "))
                    .build();
            entries.add(entry);

            entriesByFile.computeIfAbsent(file.toString(), k -> new ArrayList<>()).add(entry);

        } catch (IOException e) {
            log.warn("Failed to load vault file: {} - {}", file, e.getMessage());
        }
    }

    /** 写入新 md 文件 */
    private void writeEntryToFile(KnowledgeEntry entry) {
        String dir = switch (entry.getTopic()) {
            case "VOCABULARY" -> "英语启蒙";
            case "ENCYCLOPEDIA" -> "儿童百科";
            default -> "日常生活";
        };
        Path dirPath = Paths.get(vaultDir, dir);
        try {
            Files.createDirectories(dirPath);
            String filename = entry.getCombinedContent().replaceAll("[^\\u4e00-\\u9fff]", "")
                    .trim().substring(0, Math.min(10, entry.getCombinedContent().length())) + ".md";
            Path file = dirPath.resolve(filename);

            StringBuilder md = new StringBuilder();
            md.append("---\n");
            md.append("topic: ").append(entry.getTopic()).append("\n");
            md.append("subTopic: ").append(entry.getSubTopic()).append("\n");
            md.append("ageMin: ").append(entry.getAgeMin()).append("\n");
            md.append("ageMax: ").append(entry.getAgeMax()).append("\n");
            md.append("difficulty: ").append(entry.getDifficulty()).append("\n");
            md.append("tags: [").append(String.join(",", entry.getTags())).append("]\n");
            md.append("---\n\n");
            md.append("# ").append(entry.getCombinedContent()).append("\n");
            md.append(entry.getContentZh());

            Files.writeString(file, md.toString());
            log.info("Knowledge file written: {}", filename);

        } catch (IOException e) {
            log.warn("Failed to write knowledge file: {}", e.getMessage());
        }
    }

    /** 解析 YAML frontmatter（简易版，够用） */
    private Map<String, Object> parseFrontmatter(String md) {
        Map<String, Object> result = new LinkedHashMap<>();
        // 找 --- 到 --- 之间的内容
        Pattern p = Pattern.compile("(?s)^---\\s*\\n(.*?)\\n---");
        var m = p.matcher(md);
        if (!m.find()) return result;

        for (String line : m.group(1).split("\n")) {
            line = line.trim();
            if (line.isBlank()) continue;
            int colon = line.indexOf(':');
            if (colon < 0) continue;
            String key = line.substring(0, colon).trim();
            String value = line.substring(colon + 1).trim();

            if (value.startsWith("[") && value.endsWith("]")) {
                // 数组: [a, b, c]
                var list = Arrays.stream(
                        value.substring(1, value.length() - 1).split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList();
                result.put(key, list);
            } else {
                result.put(key, value);
            }
        }
        return result;
    }

    private String getString(Map<String, Object> m, String key, String def) {
        Object v = m.get(key);
        return v != null ? v.toString() : def;
    }

    private int getInt(Map<String, Object> m, String key, int def) {
        try { return Integer.parseInt(getString(m, key, String.valueOf(def))); }
        catch (Exception e) { return def; }
    }
}
