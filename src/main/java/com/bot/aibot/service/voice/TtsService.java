package com.bot.aibot.service.voice;

import com.bot.aibot.config.VoiceConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * TTS 语音合成服务
 * <p>
 * 调用 Piper sidecar HTTP API 进行文本转语音。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TtsService {

    private final VoiceConfig voiceConfig;
    private final RestTemplate restTemplate;

    /**
     * 将文本合成为语音
     *
     * @param text  待合成文本
     * @return WAV 音频字节
     */
    public byte[] synthesize(String text) {
        return synthesize(text, voiceConfig.getDefaultVoice(), voiceConfig.getDefaultSpeed());
    }

    /**
     * 将文本合成为语音（自定义参数）
     *
     * @param text   待合成文本
     * @param voice  音色
     * @param speed  语速
     * @return WAV 音频字节
     */
    public byte[] synthesize(String text, String voice, double speed) {
        String url = voiceConfig.getTtsUrl() + "/tts/synthesize";

        var request = Map.of(
                "text", text,
                "voice", voice,
                "speed", speed
        );

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        var requestEntity = new HttpEntity<>(request, headers);

        log.info("Calling TTS service: {} text='{}'", url, text.substring(0, Math.min(30, text.length())));
        long start = System.currentTimeMillis();

        var response = restTemplate.exchange(
                url,
                org.springframework.http.HttpMethod.POST,
                requestEntity,
                byte[].class
        );

        long elapsed = System.currentTimeMillis() - start;
        byte[] audioData = response.getBody();

        log.info("TTS completed in {}ms, audio size: {} bytes", elapsed,
                audioData != null ? audioData.length : 0);

        if (audioData == null || audioData.length == 0) {
            throw new RuntimeException("TTS service returned empty audio");
        }

        return audioData;
    }
}
