package com.bot.aibot.service.voice;

import com.bot.aibot.config.VoiceConfig;
import com.bot.aibot.model.AsrResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * ASR 语音识别服务
 * <p>
 * 调用 Whisper sidecar HTTP API 进行语音转文字。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AsrService {

    private final VoiceConfig voiceConfig;
    private final RestTemplate restTemplate;

    /**
     * 将音频数据转为文字
     *
     * @param audioData   PCM/WAV 音频字节
     * @param filename    文件名（用于判断格式）
     * @return 识别结果
     */
    @SuppressWarnings("unchecked")
    public AsrResult transcribe(byte[] audioData, String filename) {
        String url = voiceConfig.getAsrUrl() + "/asr/transcribe";

        // 构建 multipart 请求
        var bodyBuilder = new MultipartBodyBuilder();
        bodyBuilder.part("file", new ByteArrayResource(audioData) {
            @Override
            public String getFilename() {
                return filename != null ? filename : "audio.wav";
            }
        });

        var headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        var requestEntity = org.springframework.http.RequestEntity
                .post(url)
                .headers(headers)
                .body(bodyBuilder.build());

        log.info("Calling ASR service: {}", url);
        long start = System.currentTimeMillis();

        var response = restTemplate.exchange(requestEntity, Map.class);
        Map<String, Object> body = response.getBody();

        long elapsed = System.currentTimeMillis() - start;
        log.info("ASR completed in {}ms", elapsed);

        if (body == null) {
            throw new RuntimeException("ASR service returned empty response");
        }

        return AsrResult.builder()
                .text((String) body.getOrDefault("text", ""))
                .language((String) body.getOrDefault("language", "unknown"))
                .languageProbability((Double) body.getOrDefault("language_probability", 0.0))
                .durationMs(elapsed)
                .build();
    }
}
