package com.bot.aibot.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * 开机自检 — 启动时检查所有依赖服务是否可用
 */
@Slf4j
@Component
public class StartupHealthCheck implements CommandLineRunner {

    private final Environment env;
    private final RestTemplate restTemplate;

    public StartupHealthCheck(Environment env, RestTemplate restTemplate) {
        this.env = env;
        this.restTemplate = restTemplate;
    }

    @Override
    public void run(String... args) {
        log.info("====== 开机自检 ======");
        check("Ollama", getOllamaUrl() + "/api/tags");
        check("Whisper ASR", getAsrUrl() + "/health", true);
        check("TTS", getTtsUrl() + "/health", true);
        checkDeepSeek();
        log.info("====== 自检完成 ======");
    }

    private void checkDeepSeek() {
        String apiKey = env.getProperty("llm.deepseek-api-key", "");
        if (apiKey == null || apiKey.isBlank()) {
            log.info("[SKIP] DeepSeek 未配置 API Key（可选）");
            return;
        }
        try {
            var headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            var body = Map.of("model", "deepseek-v4-flash",
                    "messages", java.util.List.of(Map.of("role", "user", "content", "hi")),
                    "max_tokens", 1);

            var resp = restTemplate.postForEntity(
                    getDeepseekUrl() + "/chat/completions",
                    new HttpEntity<>(body, headers), Map.class);

            if (resp.getStatusCode().is2xxSuccessful()) {
                log.info("[OK] DeepSeek 连接正常");
            }
        } catch (Exception e) {
            log.info("[SKIP] DeepSeek 连接失败（可选）: {}", e.getMessage().substring(0, Math.min(50, e.getMessage().length())));
        }
    }

    private void check(String name, String url) { check(name, url, false); }

    private void check(String name, String url, boolean optional) {
        try {
            var resp = restTemplate.getForEntity(url, Map.class);
            if (resp.getStatusCode().is2xxSuccessful()) {
                log.info("[OK] {} 正常", name);
                return;
            }
        } catch (Exception e) {
            if (optional) {
                log.info("[SKIP] {} 未启动（可选）", name);
                return;
            }
            log.warn("[FAIL] {} 不可用: {}", name, e.getMessage().substring(0, Math.min(60, e.getMessage().length())));
        }
    }

    private String getOllamaUrl() { return env.getProperty("llm.ollama-url", "http://localhost:11434"); }
    private String getAsrUrl() { return env.getProperty("voice.asr-url", "http://localhost:8001"); }
    private String getTtsUrl() { return env.getProperty("voice.tts-url", "http://localhost:8002"); }
    private String getDeepseekUrl() { return env.getProperty("llm.deepseek-url", "https://api.deepseek.com"); }
}
