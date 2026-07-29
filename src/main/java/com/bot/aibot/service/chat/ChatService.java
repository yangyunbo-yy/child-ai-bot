package com.bot.aibot.service.chat;

import com.bot.aibot.config.RagConfig;
import com.bot.aibot.model.ChatMessage;
import com.bot.aibot.model.ChatRequest;
import com.bot.aibot.model.ChatResponse;
import com.bot.aibot.model.ChildProfile;
import com.bot.aibot.model.ConversationRecord;
import com.bot.aibot.service.knowledge.RagService;
import com.bot.aibot.service.learning.ChildProfileStore;
import com.bot.aibot.service.learning.ConversationHistoryStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 对话编排服务
 * <p>
 * 协调 ASR → LLM → TTS 全链路，管理会话上下文。
 * 集成：RAG知识检索、历史会话记忆、孩子身份识别、名字提取。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final LlmRouter llmRouter;
    private final ChildPromptStrategy promptStrategy;
    private final ConversationContext conversationContext;
    private final ProactiveService proactiveService;
    private final RagService ragService;
    private final RagConfig ragConfig;
    private final ConversationHistoryStore historyStore;
    private final ChildProfileStore childProfileStore;
    private final AdaptiveDifficultyService adaptiveDifficulty;

    /** sessionId → 是否被打断（用于语音打断场景） */
    private final Map<String, Boolean> interruptedSessions = new ConcurrentHashMap<>();

    /** 打断某个会话的当前回复 */
    public void interrupt(String sessionId) {
        interruptedSessions.put(sessionId, true);
        log.info("Session interrupted: {}", sessionId);
    }

    /** 检查当前会话是否被打断 */
    private boolean isInterrupted(String sessionId) {
        return interruptedSessions.getOrDefault(sessionId, false);
    }

    // 名字提取
    private static final Pattern NAME_PATTERN = Pattern.compile(
            "(?:我叫|我是|我的名字是|名字是|可以叫我|叫我)([\\u4e00-\\u9fff]{1,6})"
    );
    // 关系检测：我是哥哥/姐姐/弟弟/妹妹 → 切换说话人
    private static final Pattern RELATION_PATTERN = Pattern.compile(
            "(?:我是|我来|换)(哥哥|姐姐|弟弟|妹妹|爸爸|妈妈)");
    // 当前说话人跟踪：sessionId → (childId, name)
    private final Map<String, String[]> activeSpeaker = new ConcurrentHashMap<>();

    /**
     * 处理文本对话请求
     */
    public ChatResponse processTextChat(ChatRequest request) {
        String sessionId = resolveSessionId(request);
        String text = request.getText();
        String ageGroup = resolveAgeGroup(request);
        String childName = request.getChildName();
        String childId = request.getChildId();  // 提前声明

        // ─── 0.5 多人识别：检测"我是哥哥""换妹妹"等切换语句 ───
        var relation = RELATION_PATTERN.matcher(text);
        if (relation.find()) {
            String role = relation.group(1);
            log.info("Speaker switch detected: role={}", role);
            // 生成新的 childId 给这个角色
            String newChildId = "child_" + role + "_" + sessionId.hashCode();
            childProfileStore.getOrCreate(newChildId, ageGroup);
            childProfileStore.updateName(newChildId, role);
            activeSpeaker.put(sessionId, new String[]{newChildId, role});
            return ChatResponse.builder()
                    .reply("好的" + role + "！你想学什么呀？")
                    .emotion("happy").modelSource("system").build();
        }

        // 用上次活跃的说话人
        var lastSpeaker = activeSpeaker.get(sessionId);
        if (lastSpeaker != null && childId == null) {
            childId = lastSpeaker[0];
            if (childName == null) childName = lastSpeaker[1];
        }

        // ─── 1. 名字提取 + 跨会话关联 ───
        if (childName == null || childName.isBlank()) {
            childName = extractName(text);
        }

        // 如果有名字，查找是否已有同名档案；如有则复用其 childId
        if (childId == null || childId.isBlank()) {
            if (childName != null) {
                var existing = childProfileStore.findByName(childName);
                if (existing.isPresent()) {
                    childId = existing.get().getChildId();
                    log.info("Found existing profile for '{}': childId={}", childName, childId);
                }
            }
            if (childId == null || childId.isBlank()) {
                childId = "child_" + sessionId.hashCode();
            }
        }

        // 确保档案存在，更新名字
        childProfileStore.getOrCreate(childId, ageGroup);
        if (childName != null) {
            childProfileStore.updateName(childId, childName);
            log.info("Name set: {} -> childId={}", childName, childId);
        }

        log.info("Chat [childId={}, sessionId={}, age={}]: '{}'", childId, sessionId, ageGroup, text);

        // ─── 2. 偏好提取 ───
        extractPreferences(childId, text);

        // ─── 2.5 更新活跃 ───
        childProfileStore.touch(childId);

        // ─── 3. 构建 System Prompt（根据模式切换） ───
        String mode = request.getMode() != null ? request.getMode() : "free";
        String systemPrompt = promptStrategy.getSystemPrompt(ageGroup, childName, mode);
        log.debug("Using mode={} for sessionId={}", mode, sessionId);

        // ─── 3.5 收集孩子个性档案（由 LlmRouter 作为独立消息注入） ───
        String profileDesc = "";
        try {
            var profile = childProfileStore.get(childId);
            if (profile.isPresent()) {
                profileDesc = profile.get().toDescription();
                log.debug("Child profile: {}", profileDesc);
            }
        } catch (Exception e) {
            log.warn("Profile fetch failed: {}", e.getMessage());
        }

        // ─── 4. 注入 RAG 知识 ───
        if (ragConfig.isEnabled()) {
            try {
                String ragCtx = ragService.retrieveContext(text, ageGroup);
                if (!ragCtx.isBlank()) {
                    systemPrompt = systemPrompt + "\n\n" + ragCtx;
                }
            } catch (Exception e) {
                log.warn("RAG failed: {}", e.getMessage());
            }
        }

        // ─── 5. RAG 知识保留（作为参考信息） ───
        // 历史会话和历史查询全部由 MCP 工具处理，不再注入 System Prompt

        // ─── 7. 上下文补全：短句且上一轮有话题时，自动补全关联上下文 ───
        String enrichedText = text;
        var lastAssistant = conversationContext.getHistory(sessionId).stream()
                .filter(m -> "assistant".equals(m.getRole()))
                .reduce((first, second) -> second).orElse(null);
        if (lastAssistant != null && text.length() >= 1 && text.length() <= 6) {
            // 从上一轮 AI 回复中提取话题关键词（取前 20 字）
            String lastTopic = lastAssistant.getContent();
            if (lastTopic.length() > 20) lastTopic = lastTopic.substring(0, 20);
            enrichedText = text + "，继续聊刚才的" + lastTopic + "...";
            log.info("Context enriched: '{}' -> '{}'", text, enrichedText);
        }

        // ─── 8. 保存到上下文 ───
        conversationContext.addUserMessage(sessionId, enrichedText);
        List<ChatMessage> history = conversationContext.getHistory(sessionId);

        // ─── 8. 调用 LLM（传递档案作为独立上下文消息） ───
        String reply = llmRouter.chat(systemPrompt, history, profileDesc);

        // ─── 9. 持久化保存 ───
        long now = System.currentTimeMillis();
        historyStore.save(ConversationRecord.builder()
                .childId(childId).sessionId(sessionId).role("user")
                .content(text).ageGroup(ageGroup).timestamp(now).build());
        historyStore.save(ConversationRecord.builder()
                .childId(childId).sessionId(sessionId).role("assistant")
                .content(reply).ageGroup(ageGroup).timestamp(now + 1).build());

        // ─── 10. 保存回复到上下文 ───
        conversationContext.addAssistantMessage(sessionId, reply, List.of());

        // ─── 10.5 自适应难度评估 ───
        try {
            var diff = adaptiveDifficulty.evaluate(childId, text, ageGroup);
            if (diff.shouldChange) {
                log.info("Adaptive difficulty: childId={}, {} -> {} (score={})",
                        childId, ageGroup, diff.getSuggestedLevel(), diff.getAverageScore());
                // 更新档案中的年龄组
                childProfileStore.getOrCreate(childId, diff.getSuggestedLevel());
            }
        } catch (Exception e) {
            log.warn("Adaptive difficulty evaluation failed: {}", e.getMessage());
        }

        // ─── 11. 返回 ───
        return ChatResponse.builder()
                .reply(reply)
                .emotion(detectEmotion(reply))
                .words(List.of())
                .modelSource(llmRouter.getModelSource())
                .build();
    }

    /**
     * 构建历史查询指令 — 嵌入到 System Prompt 中，让 LLM 能回答"昨天学了什么"等问题
     */
    private String buildHistoryInstruction(String childId) {
        var profile = childProfileStore.get(childId);
        String name = profile.map(p -> p.getName() != null ? p.getName() : "宝宝").orElse("宝宝");

        // 从历史中提取今天学过的词（简化版：取今天所有 user 消息的关键词）
        var todayRecords = historyStore.findByDate(LocalDate.now());
        long learnedCount = todayRecords.stream()
                .filter(r -> "user".equals(r.getRole()))
                .count();

        return String.format(
                "【重要指令】\n"
                + "孩子的名字是%s。当孩子问\"昨天学了什么\"\"之前学过什么\"等关于历史的问题时，\n"
                + "直接根据你记忆中的对话内容回答即可。\n"
                + "今天孩子已经发了%d条消息。",
                name, learnedCount);
    }

    /** 从对话中提取孩子的偏好信息 */
    private void extractPreferences(String childId, String text) {
        if (text == null || text.isBlank()) return;

        // 我喜欢XX → 添加入 likes（只取汉字，避免标点）
        var likePattern = java.util.regex.Pattern.compile(
                "(?:我喜欢|我最喜欢|我好喜欢|我爱)([\\u4e00-\\u9fff]{1,8})");
        var m1 = likePattern.matcher(text);
        while (m1.find()) {
            String item = m1.group(1);
            if (item.length() >= 1) childProfileStore.addLike(childId, item);
        }

        // 我不喜欢XX / 我讨厌XX → 添加入 dislikes
        var dislikePattern = java.util.regex.Pattern.compile(
                "(?:我不喜欢|我讨厌|我好讨厌|最讨厌)([\\u4e00-\\u9fff]{1,8})");
        var m2 = dislikePattern.matcher(text);
        while (m2.find()) {
            String item = m2.group(1);
            if (item.length() >= 1) childProfileStore.addDislike(childId, item);
        }

        // 我的爱好是XX / 我喜欢做XX → 添加入 hobbies
        var hobbyPattern = java.util.regex.Pattern.compile(
                "(?:我的爱好是|我喜欢[了]?(?:唱歌|跳舞|画画|弹琴|运动|读书|看动画|积木|乐高|拼图|游泳|跑步|打球|玩|听故事))");
        var m3 = hobbyPattern.matcher(text);
        if (m3.find()) {
            String full = m3.group();
            // 提取"喜欢"后面的内容
            for (var h : new String[]{"唱歌","跳舞","画画","弹琴","运动","读书","看动画","积木","乐高","拼图","游泳","跑步","打球","听故事"}) {
                if (full.contains(h)) {
                    childProfileStore.addHobby(childId, h);
                    break;
                }
            }
        }

        // 我的性格XX / 我很XX（活泼、开朗、安静等）
        var personalityPattern = java.util.regex.Pattern.compile(
                "(?:我的性格|我很|我性格|我比较)(\\S{2,6})");
        var m4 = personalityPattern.matcher(text);
        if (m4.find()) {
            String trait = m4.group(1);
            var validTraits = List.of("活泼","开朗","安静","调皮","好动","文静","乖巧","勇敢","胆小","乐观","温柔");
            for (var v : validTraits) {
                if (trait.contains(v)) {
                    childProfileStore.setPersonality(childId, v);
                    break;
                }
            }
        }
    }

    /** 判断是否为历史查询 */
    private boolean isHistoryQuery(String text) {
        if (text == null) return false;
        String t = text.toLowerCase();
        return t.contains("昨天") || t.contains("之前") || t.contains("以前")
                || t.contains("学过") || t.contains("学了") || t.contains("记得")
                || t.contains("上次") || t.contains("前几") || t.contains("回顾")
                || t.contains("历史") || t.contains("记录") || t.contains("学过什么")
                || t.contains("学了什么") || t.contains("我们学");
    }

    /** 自动查询历史并格式化 */
    private String queryHistoryForContext(String childId, String query) {
        StringBuilder sb = new StringBuilder("\n【历史记录查询结果】\n");

        // 查今天的
        var today = historyStore.findByDate(LocalDate.now());
        if (!today.isEmpty()) {
            sb.append("今天对话：\n");
            today.stream().limit(6).forEach(r -> {
                String who = "user".equals(r.getRole()) ? "孩子" : "小智";
                String c = r.getContent();
                if (c.length() > 80) c = c.substring(0, 80) + "...";
                sb.append(who).append(": ").append(c).append("\n");
            });
        }

        // 如果提到昨天，也查昨天的
        if (query.contains("昨天")) {
            var yesterday = historyStore.findByDate(LocalDate.now().minusDays(1));
            if (!yesterday.isEmpty()) {
                sb.append("昨天对话：\n");
                yesterday.stream().limit(6).forEach(r -> {
                    String who = "user".equals(r.getRole()) ? "孩子" : "小智";
                    String c = r.getContent();
                    if (c.length() > 80) c = c.substring(0, 80) + "...";
                    sb.append(who).append(": ").append(c).append("\n");
                });
            } else {
                sb.append("昨天没有找到对话记录。\n");
            }
        }

        return sb.toString();
    }

    /**
     * 从文本中提取孩子名字
     */
    private String extractName(String text) {
        if (text == null || text.isBlank()) return null;
        var m = NAME_PATTERN.matcher(text);
        if (!m.find()) return null;
        // 去除提取结果中的非汉字字符（逗号、空格等）
        String name = m.group(1);
        name = name.replaceAll("[^\\u4e00-\\u9fff]", "");
        return name.isEmpty() ? null : name;
    }

    private String resolveSessionId(ChatRequest req) {
        String sid = req.getSessionId();
        return (sid != null && !sid.isBlank()) ? sid : java.util.UUID.randomUUID().toString();
    }

    private String resolveChildId(ChatRequest req, String sessionId) {
        String cid = req.getChildId();
        if (cid == null || cid.isBlank()) {
            cid = "child_" + sessionId.hashCode();
        }
        // 确保档案存在
        childProfileStore.getOrCreate(cid, req.getAgeGroup());
        return cid;
    }

    private String resolveAgeGroup(ChatRequest req) {
        return (req.getAgeGroup() != null && !req.getAgeGroup().isBlank())
                ? req.getAgeGroup() : "5-7";
    }

    public ChatResponse processVoiceChat(String text, String ageGroup, String sessionId) {
        return processTextChat(ChatRequest.builder()
                .text(text).ageGroup(ageGroup).sessionId(sessionId).build());
    }

    public ChatResponse getProactiveEngagement(String sessionId, String ageGroup) {
        int round = conversationContext.getProactiveRound(sessionId);
        var msg = proactiveService.getProactiveMessage(ageGroup, round);
        conversationContext.incrementProactiveRound(sessionId);
        return ChatResponse.builder()
                .reply(msg.text()).emotion(msg.emotion())
                .modelSource("proactive").proactive(true).build();
    }

    public ChatResponse checkProactive(String sessionId, String ageGroup) {
        if (conversationContext.shouldProactive(sessionId)) {
            return getProactiveEngagement(sessionId, ageGroup);
        }
        return ChatResponse.builder().proactive(false).modelSource("proactive").build();
    }

    public Map<String, Object> getSessionStatus(String sessionId) {
        return Map.of(
                "sessionId", sessionId,
                "active", !conversationContext.isExpired(sessionId),
                "shouldProactive", conversationContext.shouldProactive(sessionId),
                "proactiveRound", conversationContext.getProactiveRound(sessionId),
                "messageCount", conversationContext.getHistory(sessionId).size()
        );
    }

    private String detectEmotion(String reply) {
        // 鼓励类 → encouraging
        if (reply.contains("真棒") || reply.contains("厉害") || reply.contains("好棒")
                || reply.contains("Great") || reply.contains("Good job")) {
            return "encouraging";
        }
        // 提问类 → curious
        if (reply.toLowerCase().contains("guess") || reply.contains("猜猜")
                || reply.contains("你猜") || reply.contains("谜语")) {
            return "curious";
        }
        // 惊讶 → surprised
        if (reply.contains("哇") || reply.contains("咦") || reply.contains("哦")) {
            return "surprised";
        }
        // 提问/引导 → happy
        if (reply.contains("?") || reply.contains("？")) return "happy";
        // 思考 → thinking
        if (reply.contains("想") || reply.contains("嗯") || reply.contains("让")) {
            return "thinking";
        }
        // 讲故事 → storytelling
        if (reply.contains("从前") || reply.contains("故事") || reply.contains("Once upon")) {
            return "storytelling";
        }
        return "happy";
    }
}
