package com.bot.aibot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * LLM 路由配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "llm")
public class LlmConfig {
    /** DeepSeek API key */
    private String deepseekApiKey = "";

    /** DeepSeek API 地址 */
    private String deepseekUrl = "https://api.deepseek.com";

    /** DeepSeek 模型名 */
    private String deepseekModel = "deepseek-v4-flash";

    /** Ollama 服务地址 */
    private String ollamaUrl = "http://localhost:11434";

    /** Ollama 模型名 */
    private String ollamaModel = "qwen2.5:1.5b";

    /** LLM 调用超时（毫秒） */
    private long timeoutMs = 30000L;

    /** 路由策略: deepseek_first / ollama_only */
    private String strategy = "deepseek_first";
}
