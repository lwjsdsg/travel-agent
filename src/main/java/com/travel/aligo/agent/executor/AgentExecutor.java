package com.travel.aligo.agent.executor;

import com.travel.aligo.agent.model.Step;
import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.skill.model.SkillResult;
import com.travel.aligo.skill.registry.SkillRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AgentExecutor {

    private final SkillRegistry skillRegistry;

    /**
     * 执行方法（支持上下文）
     */
    public SkillResult execute(Step step, ExecutionContext context) {

        // 基础校验
        if (step == null || step.getSkill() == null || step.getSkill().isBlank()) {
            return SkillResult.fail("步骤无效");
        }

        try {
            // 获取 skill
            Skill skill = skillRegistry.getSkill(step.getSkill());

            // 执行 skill，传入 context
            SkillResult result = skill.execute(step.getInput(), context);

            if (result == null) {
                return SkillResult.fail("Skill返回为空: " + step.getSkill());
            }

            // 成功结果写入上下文
            if (result.isSuccess() && result.getType() != null && result.getData() != null) {

                context.put(result.getType(), result.getData());
            }

            return result;

        } catch (Exception e) {
            log.error("Skill执行异常: {}", step.getSkill(), e);
            return SkillResult.fail(e.getMessage());
        }
    }
}