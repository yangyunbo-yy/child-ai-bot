package com.bot.aibot.service.knowledge;

import com.bot.aibot.config.LlmConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * 嵌入服务 — 调用 Ollama /api/embed 生成向量
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final LlmConfig llmConfig;
    private final RestTemplate restTemplate;

    /** nomic-embed-text 嵌入维度 */
    public static final int EMBEDDING_DIMENSION = 768;

    /** 专用嵌入模型（轻量，274MB，专门做向量化） */
    private static final String EMBED_MODEL = "nomic-embed-text:latest";

    /**
     * 对单条文本生成嵌入向量
     */
    @SuppressWarnings("unchecked")
    public float[] embed(String text) {
        String url = llmConfig.getOllamaUrl() + "/api/embed";
        var body = Map.of("model", EMBED_MODEL, "input", text);

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var request = new HttpEntity<>(body, headers);

        log.debug("Embedding: '{}'", text.substring(0, Math.min(40, text.length())));

        Map<String, Object> response = restTemplate.postForEntity(url, request, Map.class).getBody();
        if (response == null || !response.containsKey("embeddings")) {
            throw new RuntimeException("Ollama embed returned no embeddings");
        }

        var rawEmbeddings = (List<List<Double>>) response.get("embeddings");
        if (rawEmbeddings.isEmpty()) {
            throw new RuntimeException("Ollama embed returned empty embeddings list");
        }

        List<Double> vector = rawEmbeddings.get(0);
        float[] result = new float[vector.size()];
        for (int i = 0; i < vector.size(); i++) {
            result[i] = vector.get(i).floatValue();
        }

        log.debug("Embedding done, dimension={}", result.length);
        return result;
    }

    /**
     * 批量嵌入 — 一次请求嵌入多条文本
     */
    @SuppressWarnings("unchecked")
    public List<float[]> embedBatch(List<String> texts) {
        String url = llmConfig.getOllamaUrl() + "/api/embed";
        var body = Map.of("model", EMBED_MODEL, "input", texts);

        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        var request = new HttpEntity<>(body, headers);

        log.info("Batch embedding {} texts...", texts.size());
        Map<String, Object> response = restTemplate.postForEntity(url, request, Map.class).getBody();

        if (response == null || !response.containsKey("embeddings")) {
            throw new RuntimeException("Ollama batch embed returned no embeddings");
        }

        var rawEmbeddings = (List<List<Double>>) response.get("embeddings");
        return rawEmbeddings.stream().map(vec -> {
            float[] arr = new float[vec.size()];
            for (int i = 0; i < vec.size(); i++) arr[i] = vec.get(i).floatValue();
            return arr;
        }).toList();
    }

    /**
     * 检查 Ollama 嵌入是否可用
     */
    public boolean isAvailable() {
        try {
            embed("test");
            return true;
        } catch (Exception e) {
            log.warn("Embedding service unavailable: {}", e.getMessage());
            return false;
        }
    }
}
