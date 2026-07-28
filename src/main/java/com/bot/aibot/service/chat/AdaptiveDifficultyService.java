package com.bot.aibot.service.chat;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 自适应难度评估 — 根据孩子每次回答情况动态调整教学难度
 */
@Slf4j
@Service
public class AdaptiveDifficultyService {

    /** childId → 最近 10 次评估 */
    private final Map<String, List<Evaluation>> history = new LinkedHashMap<>();

    /** 记录一次对话并评估 */
    public DifficultyResult evaluate(String childId, String userText, String currentAgeGroup) {
        var eval = new Evaluation();
        eval.text = userText;
        eval.length = userText != null ? userText.length() : 0;

        // 评估指标
        eval.sentenceLength = eval.length;
        eval.hasEnglish = userText != null && userText.matches(".*[a-zA-Z].*");
        eval.hasQuestion = userText != null && userText.contains("？") || (userText != null && userText.contains("?"));
        eval.wordCount = userText != null ? userText.replaceAll("[，。！？\\s]+", " ").split(" ").length : 0;

        // 计算分数：句子越长、有英文、有问句 → 能力越强
        eval.score = Math.min(10, eval.wordCount * 0.5 + (eval.hasEnglish ? 2 : 0) + (eval.hasQuestion ? 1 : 0));

        // 保存最近10次
        history.computeIfAbsent(childId, k -> new ArrayList<>());
        var list = history.get(childId);
        list.add(eval);
        while (list.size() > 10) list.remove(0);

        // 基于滚动平均分确定建议难度
        double avgScore = list.stream().mapToDouble(e -> e.score).average().orElse(3);
        String suggestedGroup = avgScore > 6 ? "5-7" : "2-4";

        // 如果分数在中间地带（4-6），保持当前级别不频繁切换
        if (avgScore >= 4 && avgScore <= 6) {
            suggestedGroup = currentAgeGroup;
        }

        log.debug("Adaptive: childId={}, avgScore={:.1f}, current={}, suggest={}",
                childId, avgScore, currentAgeGroup, suggestedGroup);

        return new DifficultyResult(
                currentAgeGroup,
                suggestedGroup,
                avgScore,
                list.size() >= 5 && !currentAgeGroup.equals(suggestedGroup)
        );
    }

    /** 是否需要升级 */
    public boolean shouldUpgrade(String childId, String currentGroup) {
        if (!history.containsKey(childId)) return false;
        var recent = history.get(childId).stream()
                .skip(Math.max(0, history.get(childId).size() - 5))
                .collect(Collectors.toList());
        if (recent.size() < 5) return false;
        double avg = recent.stream().mapToDouble(e -> e.score).average().orElse(0);
        return avg > 7 && "2-4".equals(currentGroup);
    }

    /** 是否需要降级 */
    public boolean shouldDowngrade(String childId, String currentGroup) {
        if (!history.containsKey(childId)) return false;
        var recent = history.get(childId).stream()
                .skip(Math.max(0, history.get(childId).size() - 5))
                .collect(Collectors.toList());
        if (recent.size() < 5) return false;
        double avg = recent.stream().mapToDouble(e -> e.score).average().orElse(10);
        return avg < 3 && "5-7".equals(currentGroup);
    }

    // ─── 内部类 ───

    static class Evaluation {
        String text;
        int length;
        int wordCount;
        boolean hasEnglish;
        boolean hasQuestion;
        double score;
        double sentenceLength;
    }

    @Data
    public static class DifficultyResult {
        public final String currentLevel;
        public final String suggestedLevel;
        public final double averageScore;
        public final boolean shouldChange;

        public DifficultyResult(String currentLevel, String suggestedLevel,
                                double averageScore, boolean shouldChange) {
            this.currentLevel = currentLevel;
            this.suggestedLevel = suggestedLevel;
            this.averageScore = Math.round(averageScore * 10) / 10.0;
            this.shouldChange = shouldChange;
        }
    }
}
