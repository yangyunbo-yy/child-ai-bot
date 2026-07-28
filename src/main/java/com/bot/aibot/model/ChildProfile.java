package com.bot.aibot.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 孩子档案 — 身份 + 个性 + 偏好
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChildProfile {
    private String childId;          // 唯一ID
    private String name;             // 名字
    private String ageGroup;         // "2-4" | "5-7"
    private String firstSessionId;

    // 个性特征
    private String personality;      // 性格描述（如"活泼开朗"）
    @Builder.Default
    private List<String> hobbies = new ArrayList<>();     // 爱好（唱歌、画画、搭积木）
    @Builder.Default
    private List<String> likes = new ArrayList<>();       // 喜欢的（小狗、蓝色、苹果）
    @Builder.Default
    private List<String> dislikes = new ArrayList<>();    // 不喜欢的（青椒、下雨）
    private String notes;            // 自由备注

    // 统计
    private int totalMessages;
    private long createdAt;
    private long lastActiveAt;

    /** 获取个性描述的文本摘要 */
    public String toDescription() {
        var parts = new ArrayList<String>();
        if (name != null) parts.add("名字：" + name);
        if (personality != null) parts.add("性格：" + personality);
        if (hobbies != null && !hobbies.isEmpty()) parts.add("爱好：" + String.join("、", hobbies));
        if (likes != null && !likes.isEmpty()) parts.add("喜欢：" + String.join("、", likes));
        if (dislikes != null && !dislikes.isEmpty()) parts.add("不喜欢：" + String.join("、", dislikes));
        if (notes != null) parts.add("备注：" + notes);
        return String.join(" | ", parts);
    }
}
