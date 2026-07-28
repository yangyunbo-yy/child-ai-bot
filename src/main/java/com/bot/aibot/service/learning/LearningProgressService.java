package com.bot.aibot.service.learning;

import com.bot.aibot.model.ConversationRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 学习进度追踪服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LearningProgressService {

    private final ConversationHistoryStore historyStore;
    private final ChildProfileStore childProfileStore;

    // 预定义的学习词库
    private static final List<String> WORD_LIST = List.of(
            "apple","dog","cat","fish","bird","red","blue","yellow","green",
            "white","black","one","two","three","four","five","mother","father",
            "eye","nose","ear","mouth","hand","banana","milk","water","rice","egg",
            "elephant","monkey","panda","rabbit","sister","brother"
    );

    /** 获取某个孩子今天的学习进度 */
    public Map<String, Object> getTodayProgress(String childId) {
        var records = historyStore.findByDate(LocalDate.now());
        records = records.stream()
                .filter(r -> childId.equals(r.getChildId()))
                .toList();

        // 提取学过的单词
        var learned = new LinkedHashSet<String>();
        for (var r : records) {
            if (!"assistant".equals(r.getRole())) continue;
            String content = r.getContent().toLowerCase();
            for (var word : WORD_LIST) {
                if (content.contains(word)) learned.add(word);
            }
        }

        return Map.of(
                "date", LocalDate.now().toString(),
                "totalMessages", records.size(),
                "wordsLearned", learned.stream().toList(),
                "wordsCount", learned.size(),
                "childId", childId
        );
    }

    /** 获取总学习统计 */
    public Map<String, Object> getTotalStats(String childId) {
        var records = historyStore.findByChildId(childId);
        var profile = childProfileStore.get(childId);

        var learned = new LinkedHashSet<String>();
        var topics = new LinkedHashSet<String>();
        for (var r : records) {
            if (!"assistant".equals(r.getRole())) continue;
            String c = r.getContent().toLowerCase();
            for (var word : WORD_LIST) {
                if (c.contains(word)) learned.add(word);
            }
            for (var kw : List.of("颜色","动物","数字","食物","身体","家庭","自然","礼貌","安全","卫生")) {
                if (c.contains(kw)) topics.add(kw);
            }
        }

        return Map.of(
                "childId", childId,
                "name", profile.map(p -> p.getName() != null ? p.getName() : "").orElse(""),
                "totalWords", learned.size(),
                "words", learned.stream().limit(20).toList(),
                "totalMessages", records.size(),
                "topicsCovered", topics.stream().toList(),
                "topicsCount", topics.size()
        );
    }
}
