package com.travel.aligo.infrastructure.external.openai.dto;

import lombok.Data;
import java.util.List;

@Data
public class ChatResponse {

    private List<Choice> choices; // OpenAI 返回的选择列表

    @Data
    public static class Choice {
        private Message message;

        @Data
        public static class Message {
            private String content; // AI 返回的文本内容
            private List<Step> steps; // 步骤列表

            @Data
            public static class Step {
                private String id;         // 步骤 ID
                private String skill;      // 技能名称
                private String input;      // 技能输入参数
                private List<String> dependsOn; // 依赖的步骤 ID
                private int priority;      // 步骤的优先级
            }
        }
    }
}