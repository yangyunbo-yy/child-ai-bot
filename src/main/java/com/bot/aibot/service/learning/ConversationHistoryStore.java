package com.bot.aibot.service.learning;

import com.bot.aibot.model.ConversationRecord;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 会话历史持久化存储（CSV 格式，免 Jackson 依赖）
 * <p>
 * 格式: timestamp|childId|sessionId|role|ageGroup|content
 * 每天一个文件: chat-2026-07-25.csv
 */
@Slf4j
@Service
public class ConversationHistoryStore {

    @Value("${app.data-dir:./data/conversations}")
    private String dataDir;

    private Path basePath;

    @PostConstruct
    public void init() {
        basePath = Paths.get(dataDir);
        try {
            Files.createDirectories(basePath);
            log.info("History store: {}", basePath.toAbsolutePath());
        } catch (Exception e) {
            log.error("Failed to create data dir: {}", e.getMessage());
        }
    }

    /** 记录一条消息 */
    public void save(ConversationRecord record) {
        try {
            String dateStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
            Path file = basePath.resolve("chat-" + dateStr + ".csv");
            // 写入: timestamp|childId|sessionId|role|ageGroup|content(转义)
            String content = escapeField(record.getContent());
            String line = String.format("%d|%s|%s|%s|%s|%s",
                    record.getTimestamp(),
                    record.getChildId() != null ? record.getChildId() : "",
                    record.getSessionId(),
                    record.getRole(),
                    record.getAgeGroup() != null ? record.getAgeGroup() : "",
                    content);
            try (var w = new PrintWriter(new FileWriter(file.toFile(), true))) {
                w.println(line);
            }
        } catch (Exception e) {
            log.warn("Failed to save: {}", e.getMessage());
        }
    }

    /** 按 sessionId 查询 */
    public List<ConversationRecord> findBySessionId(String sessionId) {
        return streamAll()
                .filter(r -> sessionId.equals(r.getSessionId()))
                .sorted(Comparator.comparingLong(ConversationRecord::getTimestamp))
                .collect(Collectors.toList());
    }

    /** 按关键词搜索 */
    public List<ConversationRecord> searchByKeyword(String keyword, int limit) {
        String kw = keyword.toLowerCase();
        return streamAll()
                .filter(r -> r.getContent() != null && r.getContent().toLowerCase().contains(kw))
                .sorted(Comparator.comparingLong(ConversationRecord::getTimestamp).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    /** 最近 N 条 */
    public List<ConversationRecord> getRecent(int limit) {
        return streamAll()
                .sorted(Comparator.comparingLong(ConversationRecord::getTimestamp).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    /** 所有 sessionId */
    public Set<String> getAllSessionIds() {
        return streamAll()
                .map(ConversationRecord::getSessionId)
                .collect(Collectors.toSet());
    }

    /** 按 childId 查询所有记录 */
    public List<ConversationRecord> findByChildId(String childId) {
        return streamAll()
                .filter(r -> childId.equals(r.getChildId()))
                .sorted(Comparator.comparingLong(ConversationRecord::getTimestamp))
                .collect(Collectors.toList());
    }

    /** 按日期查询 */
    public List<ConversationRecord> findByDate(LocalDate date) {
        long dayStart = date.atStartOfDay()
                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        long dayEnd = date.plusDays(1).atStartOfDay()
                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
        return streamAll()
                .filter(r -> r.getTimestamp() >= dayStart && r.getTimestamp() < dayEnd)
                .sorted(Comparator.comparingLong(ConversationRecord::getTimestamp))
                .collect(Collectors.toList());
    }

    // ─── 内部方法 ───

    private Stream<ConversationRecord> streamAll() {
        try {
            return Files.list(basePath)
                    .filter(f -> f.toString().endsWith(".csv"))
                    .flatMap(this::readLines);
        } catch (Exception e) {
            return Stream.empty();
        }
    }

    private Stream<ConversationRecord> readLines(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .filter(l -> !l.isBlank())
                    .map(this::parseLine)
                    .filter(Objects::nonNull);
        } catch (Exception e) {
            return Stream.empty();
        }
    }

    /** 解析一行 */
    private ConversationRecord parseLine(String line) {
        try {
            // 格式: timestamp|childId|sessionId|role|ageGroup|content
            int p1 = line.indexOf('|');
            int p2 = line.indexOf('|', p1 + 1);
            int p3 = line.indexOf('|', p2 + 1);
            int p4 = line.indexOf('|', p3 + 1);
            int p5 = line.indexOf('|', p4 + 1);
            if (p1 < 0 || p2 < 0 || p3 < 0 || p4 < 0 || p5 < 0) return null;

            return ConversationRecord.builder()
                    .timestamp(Long.parseLong(line.substring(0, p1)))
                    .childId(line.substring(p1 + 1, p2))
                    .sessionId(line.substring(p2 + 1, p3))
                    .role(line.substring(p3 + 1, p4))
                    .ageGroup(line.substring(p4 + 1, p5))
                    .content(unescapeField(line.substring(p5 + 1)))
                    .build();
        } catch (Exception e) {
            return null;
        }
    }

    private String escapeField(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\n", "\\n")
                .replace("\r", "\\r").replace("|", "\\p");
    }

    private String unescapeField(String s) {
        if (s == null) return "";
        return s.replace("\\p", "|").replace("\\r", "\r")
                .replace("\\n", "\n").replace("\\\\", "\\");
    }
}
