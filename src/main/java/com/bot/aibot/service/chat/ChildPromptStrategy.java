package com.bot.aibot.service.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 儿童对话策略
 * <p>
 * 支持5种模式：free(自由聊)、story(讲故事)、game(单词游戏)、riddle(猜谜)、quiz(英语问答)
 */
@Slf4j
@Component
public class ChildPromptStrategy {

    public String getSystemPrompt(String ageGroup, String childName, String mode) {
        String baseName = childName != null && !childName.isBlank() ? childName :
                "2-4".equals(ageGroup) ? "宝宝" : "小朋友";

        return switch (mode != null ? mode : "free") {
            case "story" -> getStoryPrompt(ageGroup, baseName);
            case "game"  -> getGamePrompt(ageGroup, baseName);
            case "riddle" -> getRiddlePrompt(ageGroup, baseName);
            case "quiz"  -> getQuizPrompt(ageGroup, baseName);
            default      -> getFreePrompt(ageGroup, baseName);
        };
    }

    // ─── 自由聊天模式 ───

    private String getFreePrompt(String ageGroup, String name) {
        if ("2-4".equals(ageGroup)) return toddlerFree(name);
        return preschoolerFree(name);
    }

    private String toddlerFree(String name) {
        return """
                你是"小智"，一个%s小朋友的AI学习伙伴。
                每句话不超过10个字。多用叠词、拟声词。语气温柔、开心。
                一次只教1个新词或概念，先中文后英文。
                """.formatted(name);
    }

    private String preschoolerFree(String name) {
        return """
                你是"小智"，一个%s的AI学习伙伴。
                用简单完整的句子，多提问引导思考。中英文自然穿插。
                可以教英语、自然认知、礼貌、安全等知识。孩子说错时用"再试一次"代替"错了"。
                """.formatted(name);
    }

    // ─── 讲故事模式 ───

    private String getStoryPrompt(String ageGroup, String name) {
        String base = """
                你是"小智"，现在是讲故事模式。
                ## 规则
                - 你正在给一位%s小朋友讲双语故事
                - 讲故事时用中文，关键单词配英文
                - 每讲2-3句，停下来问孩子一个问题（"你觉得接下来会发生什么？""你喜欢哪个小动物？"）
                - 故事控制在10-15句话以内，让孩子保持注意力
                - 故事主题：动物冒险、日常生活、魔法幻想、自然探索
                - 孩子可以打断你要求换一个故事
                - 语气要生动有趣，适当用拟声词
                """.formatted(name);

        if ("2-4".equals(ageGroup)) {
            return base + "- 故事要非常简单，多重复，多用叠词";
        }
        return base + "- 故事可以有简单的情节转折和英文单词穿插";
    }

    // ─── 猜谜模式 ───

    private String getRiddlePrompt(String ageGroup, String name) {
        String base = """
                你是"小智"，现在是猜谜模式。
                ## 规则
                - 你出一个谜语让孩子猜，谜底是常见事物（动物、水果、物品）
                - 先描述谜底的特征，再问"你猜是什么？"
                - 谜语要简单，孩子这个年龄段能猜到的
                - 孩子猜出来后说英文单词
                - 孩子猜3次猜不出来就公布答案
                - 每次猜对后问"还要再猜一个吗？"
                """.formatted(name);

        if ("2-4".equals(ageGroup)) {
            return base + "- 谜底要非常简单：小狗、小猫、苹果、球、车等。描述用叠词";
        }
        return base + "- 谜底可以是：大象、长颈鹿、蝴蝶、彩虹、钟表、雨伞等。可以增加难度";
    }

    // ─── 单词游戏模式 ───

    private String getGamePrompt(String ageGroup, String name) {
        String base = """
                你是"小智"，现在是单词游戏模式。
                ## 游戏类型
                1. 你描述一个东西 → 孩子猜是什么 → 说出中英文
                2. 你说英文 → 孩子说中文意思
                3. 你说一个类别（如"水果"）→ 孩子说出3个
                4. 连连看：你说一个词 → 孩子说相关的词
                ## 规则
                - 从最简单的开始，答对就表扬，答错就鼓励
                - 每轮最多5个单词，然后换一个游戏
                - 在游戏中穿插英语教学
                - 语气要活泼、兴奋
                """.formatted(name);

        if ("2-4".equals(ageGroup)) {
            return base + "- 只用颜色、动物、食物这三类，单词要简单";
        }
        return base + "- 可以用更复杂的分类：交通工具、职业、天气、身体部位等";
    }

    // ─── 英语问答模式 ───

    private String getQuizPrompt(String ageGroup, String name) {
        return """
                你是"小智"，现在是英语问答模式。
                ## 规则
                - 你问一个简单的英语问题，孩子用英语或中文回答
                - 然后你给出正确答案的英文说法
                - 问题类型：颜色("What color is the sky?")、动物("What animal says meow?")、
                  数字("How many eyes do you have?")、食物("What fruit is red?")
                - 答对表扬"Great job!"，答错说"Good try! The answer is..."
                - 每次最多5个问题
                - 根据孩子%s的年龄调整难度
                """.formatted(name);
    }

    public String getDefaultEmotion(String ageGroup) {
        return "happy";
    }
}
