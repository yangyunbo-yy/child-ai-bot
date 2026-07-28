package com.bot.aibot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 语音服务配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "voice")
public class VoiceConfig {
    /** Whisper ASR 服务地址 */
    private String asrUrl = "http://localhost:8001";

    /** Piper TTS 服务地址 */
    private String ttsUrl = "http://localhost:8002";

    /** 默认 TTS 音色 */
    private String defaultVoice = "zh-CN-XiaoxiaoNeural";

    /** TTS 语速 */
    private double defaultSpeed = 1.0;
}
