package com.bot.aibot.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * 手动加载 .env 文件到系统属性（不依赖第三方库）
 */
@Slf4j
@Component
public class EnvLoader {

    @PostConstruct
    public void load() {
        // Docker 环境：compose.yaml 已经传了环境变量，不需要手动加载
        if (System.getenv("DOCKER_ENV") != null || System.getProperty("docker.env") != null) {
            log.info("Docker environment detected, skipping .env load");
            return;
        }

        // 本地开发环境：手动加载 .env
        String workDir = System.getProperty("user.dir");
        String[] paths = {".env", workDir + "/.env", "../.env"};
        for (String p : paths) {
            Path path = Paths.get(p);
            if (Files.exists(path)) {
                try (var in = new FileInputStream(path.toFile())) {
                    var props = new Properties();
                    props.load(in);
                    for (var key : props.stringPropertyNames()) {
                        String value = props.getProperty(key);
                        if (System.getProperty(key) == null) {
                            System.setProperty(key, value);
                        }
                    }
                    log.info(".env loaded from: {} ({} keys)", path.toAbsolutePath(), props.size());
                    return;
                } catch (Exception e) {
                    log.warn("Failed to load .env from {}: {}", path, e.getMessage());
                }
            }
        }
        log.info("No .env file found, using defaults");
    }
}
