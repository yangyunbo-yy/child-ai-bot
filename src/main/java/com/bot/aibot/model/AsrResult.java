package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 语音识别结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsrResult {
    private String text;
    private String language;
    private double languageProbability;
    private long durationMs;
}
