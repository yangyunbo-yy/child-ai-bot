package com.bot.aibot.service.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 主动引导服务
 * <p>
 * 当孩子长时间未说话时，AI 主动发起互动。
 */
@Slf4j
@Service
public class ProactiveService {

    /** 各年龄段的引导语 */
    private static final Map<String, List<String>> PROMPTS = Map.of(
            "2-4", List.of(
                    "宝宝，我们学个颜色吧！红色 red！",
                    "小猫怎么叫？喵～喵～",
                    "看到苹果了吗？苹果是 apple 哦！",
                    "我们一起数数：1、2、3！",
                    "小狗是 dog，汪汪！宝宝说一遍？",
                    "宝宝今天开心吗？",
                    "蓝色是 blue，天空是蓝色的！"
            ),
            "5-7", List.of(
                    "我们来学个新单词吧！你想学什么？",
                    "你知道香蕉英语怎么说吗？是 banana！",
                    "我来出个谜语，你猜猜看！",
                    "今天天气怎么样？我们聊聊吧！",
                    "上次学的单词还记得吗？",
                    "我们来做个英语小游戏好不好？",
                    "你最喜欢什么动物？小狗是 dog！"
            )
    );

    /** 超时过久后的唤醒语 */
    private static final List<String> WAKE_UP = List.of(
            "宝宝还在吗？我们继续学吧！",
            "咦，怎么不说话啦？",
            "我还想和你玩呢！",
            "想不想再学一个新单词呀？"
    );

    /**
     * 获取主动引导语
     *
     * @param ageGroup 年龄段
     * @param round    第几次引导（0=首次, 1+=再次）
     * @return 引导文本和对应情绪
     */
    public ProactiveMessage getProactiveMessage(String ageGroup, int round) {
        String text;
        String emotion;

        if (round >= 2) {
            // 第三次以上 → 唤醒语
            text = WAKE_UP.get(ThreadLocalRandom.current().nextInt(WAKE_UP.size()));
            emotion = "waiting";
        } else {
            // 首次/二次 → 正常引导
            var prompts = PROMPTS.getOrDefault(ageGroup, PROMPTS.get("5-7"));
            text = prompts.get(ThreadLocalRandom.current().nextInt(prompts.size()));
            emotion = "happy";
        }

        log.info("Proactive message [round={}, age={}]: '{}'", round, ageGroup, text);
        return new ProactiveMessage(text, emotion);
    }

    public record ProactiveMessage(String text, String emotion) {}
}
