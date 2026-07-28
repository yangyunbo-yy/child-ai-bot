package com.bot.aibot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * RAG 知识库配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "rag")
public class RagConfig {
    /** 检索返回 top-K 条 */
    private int topK = 3;

    /** 最低余弦相似度阈值 */
    private double minScore = 0.45;

    /** 是否启用 RAG */
    private boolean enabled = true;

    /** 启动时自动播种知识库 */
    private boolean seedOnStartup = true;
}
