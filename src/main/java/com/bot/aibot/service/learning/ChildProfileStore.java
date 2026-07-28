package com.bot.aibot.service.learning;

import com.bot.aibot.model.ChildProfile;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 孩子档案持久化存储
 * <p>
 * 格式: childId|name|ageGroup|firstSessionId|personality|hobbies|likes|dislikes|notes|totalMessages|createdAt|lastActiveAt
 */
@Slf4j
@Service
public class ChildProfileStore {

    @Value("${app.data-dir:./data/conversations}")
    private String dataDir;

    private Path filePath;
    private Path basePath;
    private final Map<String, ChildProfile> cache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        basePath = Paths.get(dataDir);
        filePath = basePath.resolve("profiles.csv");
        try {
            Files.createDirectories(basePath);
            loadAll();
            log.info("Child profiles: {} ({} profiles)", filePath.toAbsolutePath(), cache.size());
        } catch (Exception e) {
            log.error("Failed to init profiles: {}", e.getMessage());
        }
    }

    /** 获取或创建 */
    public ChildProfile getOrCreate(String childId, String ageGroup) {
        return cache.computeIfAbsent(childId, id -> {
            long now = System.currentTimeMillis();
            var p = ChildProfile.builder()
                    .childId(id).ageGroup(ageGroup)
                    .hobbies(new ArrayList<>()).likes(new ArrayList<>()).dislikes(new ArrayList<>())
                    .totalMessages(0).createdAt(now).lastActiveAt(now)
                    .build();
            appendToFile(p);
            return p;
        });
    }

    public Optional<ChildProfile> get(String childId) {
        return Optional.ofNullable(cache.get(childId));
    }

    public Optional<ChildProfile> findByName(String name) {
        return cache.values().stream()
                .filter(p -> name.equals(p.getName()))
                .findFirst();
    }

    public ChildProfile updateName(String childId, String name) {
        var p = cache.get(childId);
        if (p == null) return null;
        p.setName(name);
        flushAll();
        return p;
    }

    /** 添加爱好 */
    public ChildProfile addHobby(String childId, String hobby) {
        var p = cache.get(childId);
        if (p == null) return null;
        if (!p.getHobbies().contains(hobby)) {
            p.getHobbies().add(hobby);
            flushAll();
            log.info("Child {} hobby added: {}", childId, hobby);
        }
        return p;
    }

    /** 添加喜欢 */
    public ChildProfile addLike(String childId, String like) {
        var p = cache.get(childId);
        if (p == null) return null;
        if (!p.getLikes().contains(like)) {
            p.getLikes().add(like);
            flushAll();
            log.info("Child {} likes added: {}", childId, like);
        }
        return p;
    }

    /** 添加不喜欢 */
    public ChildProfile addDislike(String childId, String dislike) {
        var p = cache.get(childId);
        if (p == null) return null;
        if (!p.getDislikes().contains(dislike)) {
            p.getDislikes().add(dislike);
            flushAll();
            log.info("Child {} dislikes added: {}", childId, dislike);
        }
        return p;
    }

    /** 设置性格 */
    public ChildProfile setPersonality(String childId, String personality) {
        var p = cache.get(childId);
        if (p == null) return null;
        p.setPersonality(personality);
        flushAll();
        log.info("Child {} personality: {}", childId, personality);
        return p;
    }

    public void touch(String childId) {
        var p = cache.get(childId);
        if (p != null) {
            p.setLastActiveAt(System.currentTimeMillis());
            p.setTotalMessages(p.getTotalMessages() + 1);
        }
    }

    public List<ChildProfile> getAll() {
        return List.copyOf(cache.values());
    }

    private void loadAll() {
        try {
            if (Files.exists(filePath)) {
                Files.readAllLines(filePath).stream()
                        .filter(l -> !l.isBlank())
                        .map(this::parseLine)
                        .filter(Objects::nonNull)
                        .forEach(p -> cache.put(p.getChildId(), p));
            }
        } catch (Exception e) {
            log.warn("Failed to load profiles: {}", e.getMessage());
        }
    }

    private void flushAll() {
        try (var w = new PrintWriter(new FileWriter(filePath.toFile()))) {
            for (var p : cache.values()) w.println(formatLine(p));
        } catch (Exception e) {
            log.warn("Failed to flush: {}", e.getMessage());
        }
    }

    private void appendToFile(ChildProfile p) {
        try (var w = new PrintWriter(new FileWriter(filePath.toFile(), true))) {
            w.println(formatLine(p));
        } catch (Exception e) {
            log.warn("Failed to append: {}", e.getMessage());
        }
    }

    private String encode(List<String> list) {
        return list == null ? "" : String.join(",", list);
    }

    private List<String> decode(String s) {
        if (s == null || s.isBlank()) return new ArrayList<>();
        return Arrays.stream(s.split(",", -1))
                .filter(x -> !x.isBlank())
                .collect(Collectors.toList());
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("|", "\\p").replace("\n", "\\n");
    }

    private String unescape(String s) {
        return s == null ? "" : s.replace("\\p", "|").replace("\\n", "\n");
    }

    private String formatLine(ChildProfile p) {
        return String.join("|",
                escape(p.getChildId()), escape(p.getName()),
                escape(p.getAgeGroup()), escape(p.getFirstSessionId()),
                escape(p.getPersonality()),
                encode(p.getHobbies()), encode(p.getLikes()), encode(p.getDislikes()),
                escape(p.getNotes()),
                String.valueOf(p.getTotalMessages()),
                String.valueOf(p.getCreatedAt()),
                String.valueOf(p.getLastActiveAt())
        );
    }

    private ChildProfile parseLine(String line) {
        try {
            String[] parts = line.split("\\|", 12);
            if (parts.length < 12) return null;
            return ChildProfile.builder()
                    .childId(unescape(parts[0]))
                    .name(unescape(parts[1]))
                    .ageGroup(unescape(parts[2]))
                    .firstSessionId(unescape(parts[3]))
                    .personality(unescape(parts[4]).isEmpty() ? null : unescape(parts[4]))
                    .hobbies(decode(parts[5]))
                    .likes(decode(parts[6]))
                    .dislikes(decode(parts[7]))
                    .notes(unescape(parts[8]).isEmpty() ? null : unescape(parts[8]))
                    .totalMessages(Integer.parseInt(parts[9]))
                    .createdAt(Long.parseLong(parts[10]))
                    .lastActiveAt(Long.parseLong(parts[11]))
                    .build();
        } catch (Exception e) {
            log.warn("Failed to parse profile line: {}", line.substring(0, Math.min(30, line.length())));
            return null;
        }
    }
}
