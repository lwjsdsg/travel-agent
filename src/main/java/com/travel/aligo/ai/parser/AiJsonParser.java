package com.travel.aligo.ai.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.agent.model.Plan;
import com.travel.aligo.agent.model.Step;
import org.springframework.stereotype.Component;

@Component
public class AiJsonParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public <T> T parse(String raw, Class<T> clazz) {
        try {
            String json = extractJson(raw);
            T result = objectMapper.readValue(json, clazz);

            if(clazz.equals(Plan.class)) {
                Plan plan = (Plan) result;
                for (Step step : plan.getSteps()) {
                    if(step.getPriority()==0){
                        step.setPriority(10);
                    }
                }
            }
            return result;
        } catch (Exception e) {
            throw new RuntimeException("AI JSON解析失败: " + raw, e);
        }
    }

    private String extractJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return "{}";
        }

        String content = raw.trim();

        // 去掉 ```json ```
        if (content.startsWith("```")) {
            content = content
                    .replaceAll("(?s)^```json\\s*", "")
                    .replaceAll("(?s)^```\\s*", "")
                    .replaceAll("(?s)\\s*```$", "")
                    .trim();
        }

        int start = content.indexOf("{");
        int end = content.lastIndexOf("}");

        if (start == -1 || end == -1 || start > end) {
            return "{}";
        }

        return content.substring(start, end + 1);
    }
}