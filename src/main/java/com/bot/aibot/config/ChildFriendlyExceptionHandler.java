package com.bot.aibot.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.Map;

/**
 * 全局异常处理器 — 只捕获框架级异常（不拦截业务 Exception）
 */
@Slf4j
@RestControllerAdvice
public class ChildFriendlyExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleSize() {
        return friendly("文件太大啦，说短一点吧！");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissing() {
        return friendly("少了一点信息，再说一遍完整的吧！");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMedia() {
        return friendly("这个格式我不认识，直接和我说话就好！");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethod() {
        return friendly("咦，这个方式不太对，我们换个方式吧！");
    }

    private ResponseEntity<Map<String, Object>> friendly(String msg) {
        return ResponseEntity.ok(Map.of("reply", msg, "emotion", "thinking", "done", true));
    }
}
