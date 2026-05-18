package com.travel.aligo.agent.planner;

import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.agent.prompt.PlanPromptBuilder;
import com.travel.aligo.agent.model.Plan;
import com.travel.aligo.ai.AiService;
import com.travel.aligo.ai.parser.AiJsonParser;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
//调 AI 做规划
public class IntentionAgent {

    private final ResilientAiService resilientAiService;
    private final PlanPromptBuilder planPromptBuilder;
    private final AiJsonParser aiJsonParser;

    public Plan decide(String userId, String userInput) {

        if (userInput == null || userInput.isBlank()) {
            throw new RuntimeException("用户输入不能为空");
        }

        //上下文对象，把记忆存入
        ExecutionContext context = new ExecutionContext(userId);

        String prompt = planPromptBuilder.buildPlanPrompt(userId, userInput, context);

        try {
            //请求大模型，返回结果
            String raw = resilientAiService.chat(prompt);
            //转换成plan实体类
            Plan plan = aiJsonParser.parse(raw,Plan.class);

            if (plan == null || plan.getSteps() == null) {
                Plan emptyPlan = new Plan();
                emptyPlan.setSteps(java.util.List.of());
                return emptyPlan;
            }

            plan.setExecutionContext(context);

            return plan;

        } catch (Exception e) {
            throw new RuntimeException("AI规划失败", e);
        }
    }


}
