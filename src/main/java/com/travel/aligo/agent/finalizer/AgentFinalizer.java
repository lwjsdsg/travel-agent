package com.travel.aligo.agent.finalizer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.agent.model.AgentResponse;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import com.travel.aligo.memory.facade.MemoryFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
//自然语言回复
public class AgentFinalizer {

    private final ResilientAiService resilientAiService;
    private final ObjectMapper objectMapper;
    private final MemoryFacade memoryFacade;

    public AgentResponse finalize(String userId, String userInput, ExecutionContext context) {

        AgentResponse res = new AgentResponse();

        try {
            // context
            Object itineraryObj = context.get("itinerary");
            String itineraryJson = toJson(itineraryObj);
            String rag = get(context, "rag_result");

            // 记忆
            String memory = memoryFacade.buildMemoryPrompt(userId);

            String prompt = String.format("""
                你是一个专业的旅行助手，请生成用户易读的行程说明。

                【用户问题】
                %s

                【用户记忆】
                %s

                【知识库】
                %s

                【行程(JSON)】
                %s

                【输出要求】
                1. 按“第X天”逐天描述
                2. 每天必须包含：上午 / 下午 / 晚上
                3. 语言自然，像真人助手
                4. 结合用户偏好
                5. 不要输出JSON
                6. 不要编造

                【示例】
                第1天：
                上午：...
                下午：...
                晚上：...
                """,
                    safe(userInput),
                    safe(memory),
                    safe(rag),
                    safe(itineraryJson)
            );

            //LLM
            String answer = resilientAiService.chat(prompt);

            // fallback
            if (answer == null || answer.isBlank()) {
                answer = fallback(itineraryObj);
            }

            res.setAnswer(answer);
            res.setItinerary(itineraryObj);

            //存redis

        } catch (Exception e) {
            res.setAnswer("行程已生成，但总结失败，请查看详情");
            res.setItinerary(context.get("itinerary"));
        }

        return res;
    }

    private String fallback(Object itineraryObj) {

        try {
            if (itineraryObj == null) {
                return "行程生成失败，请稍后重试";
            }

            return "已为你生成行程（简要）：\n" +
                    objectMapper.writeValueAsString(itineraryObj);

        } catch (Exception e) {
            return "行程已生成，但解析失败";
        }
    }

    private String get(ExecutionContext context, String key) {
        Object v = context.get(key);
        return v == null ? "" : v.toString();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "";
        }
    }

    private String safe(String s) {
        return (s == null || s.isBlank()) ? "无" : s;
    }
}
