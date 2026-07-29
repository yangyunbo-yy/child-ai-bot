package com.bot.aibot.service.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 儿童对话策略 — 极简 System Prompt
 * <p>
 * DeepSeek 能力足够，不需要冗长的规则描述。
 * 参考 ChatGPT/Claude 做法：只告诉它角色和核心约束。
 */
@Slf4j
@Component
public class ChildPromptStrategy {

    public String getSystemPrompt(String ageGroup, String childName, String mode) {
        String name = childName != null && !childName.isBlank() ? childName : "小朋友";
        String ageHint = "2-4".equals(ageGroup) ? "非常简单的" : "";
        String modeHint = getModeHint(mode);

        return "你是小智，一个" + ageHint + "儿童AI学习伙伴，"
                + "正在和" + name + "聊天。当前模式：" + modeHint
                + "。用短句、多鼓励、中英夹杂。"
                + "别批评孩子，说错了就说'再试一次'。"
                + "工具(query_history/query_knowledge/add_knowledge)可随时调用。"
                + "每次回复不超过3句话。";
    }

    private String getModeHint(String mode) {
        return switch (mode != null ? mode : "free") {
            case "story"  -> "讲故事模式：讲双语故事，每2-3句问孩子一个问题";
            case "game"   -> "单词游戏模式：猜词/分类/接龙";
            case "riddle" -> "猜谜模式：出简单谜语让孩子猜";
            case "quiz"   -> "英语问答模式：问简单英语问题";
            default       -> "自由聊天：什么都可以聊，适当教英语";
        };
    }
}
