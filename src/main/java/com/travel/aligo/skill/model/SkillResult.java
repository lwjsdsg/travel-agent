package com.travel.aligo.skill.model;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class SkillResult {

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 结果类型（event / preference / itinerary / text 等）
     */
    private String type;

    /**
     * 返回数据
     */
    private Object data;

    /**
     * 描述信息（错误 / 提示）
     */
    private String message;

    public SkillResult() {}

    public SkillResult(boolean success, String type, Object data, String message) {
        this.success = success;
        this.type = type;
        this.data = data;
        this.message = message;
    }

    // ===== 静态构造方法 =====

    public static SkillResult success(String type, Object data) {
        return new SkillResult(true, type, data, null);
    }

    public static SkillResult fail(String message) {
        return new SkillResult(false, null, null, message);
    }

    public static SkillResult text(String text) {
        return new SkillResult(true, "text", text, null);
    }

    public static SkillResult json(Object data) {
        return new SkillResult(true, "json", data, null);
    }

}