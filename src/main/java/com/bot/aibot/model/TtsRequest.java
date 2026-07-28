package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * TTS 合成请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TtsRequest {
    private String text;
    private String voice;
    private double speed;
}
