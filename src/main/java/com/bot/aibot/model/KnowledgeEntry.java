package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识条目 — 单条知识数据
 * <p>
 * combinedContent 为实际被向量化的字段，包含中英双语带前缀的文本。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeEntry {
    private String id;                // UUID
    private String contentZh;         // 中文内容
    private String contentEn;         // 英文内容
    private String combinedContent;   // 双语合并（被 embedding 的字段）
    private String topic;             // VOCABULARY / ENCYCLOPEDIA / DAILY_LIFE
    private String subTopic;          // ANIMALS / COLORS / NUMBERS / FOOD / BODY / FAMILY / NATURE / PLANTS / MANNERS / HYGIENE / SAFETY
    private int ageMin;               // 最低适龄 2
    private int ageMax;               // 最高适龄 7
    private String difficulty;        // BEGINNER / INTERMEDIATE
    private List<String> tags;        // 搜索标签
    private String exampleSentence;   // 例句（仅词汇类）
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
