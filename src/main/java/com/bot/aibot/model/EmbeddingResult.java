package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Ollama /api/embed 响应映射
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingResult {
    private String model;
    private List<List<Double>> embeddings;
    private long totalDuration;
    private long loadDuration;
    private int promptEvalCount;
}
