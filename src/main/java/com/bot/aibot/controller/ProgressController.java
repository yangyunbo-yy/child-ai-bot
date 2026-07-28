package com.bot.aibot.controller;

import com.bot.aibot.service.learning.LearningProgressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 学习进度 API
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final LearningProgressService progressService;

    /** 今天学了什么 */
    @GetMapping("/today")
    public ResponseEntity<Map<String, Object>> today(@RequestParam String childId) {
        return ResponseEntity.ok(progressService.getTodayProgress(childId));
    }

    /** 总学习统计 */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats(@RequestParam String childId) {
        return ResponseEntity.ok(progressService.getTotalStats(childId));
    }
}
