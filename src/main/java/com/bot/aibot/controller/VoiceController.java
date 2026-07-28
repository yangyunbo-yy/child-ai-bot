package com.bot.aibot.controller;

import com.bot.aibot.model.AsrResult;
import com.bot.aibot.service.voice.AsrService;
import com.bot.aibot.service.voice.TtsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * 语音处理接口
 * <p>
 * 提供 ASR（语音识别）和 TTS（语音合成）的 REST 接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/voice")
@RequiredArgsConstructor
public class VoiceController {

    private final AsrService asrService;
    private final TtsService ttsService;

    /**
     * 语音识别：音频 → 文本
     */
    @PostMapping(value = "/asr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AsrResult> transcribe(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("POST /api/v1/voice/asr: filename={}, size={}", file.getOriginalFilename(), file.getSize());
        AsrResult result = asrService.transcribe(file.getBytes(), file.getOriginalFilename());
        return ResponseEntity.ok(result);
    }

    /**
     * 语音合成：文本 → 音频
     * 接受 JSON 请求体: {"text": "..."}
     */
    @PostMapping("/tts")
    public ResponseEntity<byte[]> synthesize(@RequestBody Map<String, String> request) {
        String text = request.getOrDefault("text", "");
        if (text.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        log.info("POST /api/v1/voice/tts: text='{}'", text.substring(0, Math.min(30, text.length())));

        byte[] audio = ttsService.synthesize(text);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("audio/mpeg"))
                .body(audio);
    }
}
