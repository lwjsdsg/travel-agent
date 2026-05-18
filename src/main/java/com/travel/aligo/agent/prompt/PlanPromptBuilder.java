package com.travel.aligo.agent.prompt;

import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.memory.facade.MemoryFacade;
import com.travel.aligo.skill.registry.SkillRegistry;
import org.springframework.stereotype.Component;


@Component
//提示词拼装
public class PlanPromptBuilder {

    private final MemoryFacade memoryFacade;
    private final SkillRegistry skillRegistry;

        public PlanPromptBuilder(MemoryFacade memoryFacade, SkillRegistry skillRegistry) {
            this.memoryFacade = memoryFacade;
            this.skillRegistry = skillRegistry;
        }

        public String buildPlanPrompt(String userId, String userInput,  ExecutionContext context) {

            //用户记忆
            String memoryText = memoryFacade.buildMemoryPrompt(userId);

            context.setMemoryText(memoryText);

            //可用技能
            String skillText = skillRegistry.buildSkillPrompt();

            // 构建 prompt，向 AI 请求排序步骤
            return String.format("""
                你是一个智能Agent规划器，请根据用户输入生成执行计划，并根据技能自动排序执行顺序。
        
                【用户输入】
                %s
        
                【用户记忆】
                %s
        
                【可用技能】
                %s
        
                【任务目标】
                请根据以下规则生成并排序执行步骤（steps）：
        
                【规则】
                1. 只返回JSON，不要输出解释文字
                2. 根据技能的优先级自动排序步骤执行顺序
                3. 每个step必须包含：
                   - id（唯一，如 step1, step2）
                   - skill（必须来自可用技能）
                   - input（传给skill的参数）
                   - dependsOn（依赖的step id列表，没有依赖填[]）
                   - priority（优先级，根据技能确定）
                4. 确保依赖的步骤在依赖关系中的步骤之前执行
                5. 返回的步骤顺序应该是根据自动计算出的优先级，优先级低的步骤先执行
                6. 如果无法判断，返回 {"steps":[]}
                7. **从用户输入的自由格式中提取出关键信息**，例如：出发地、目的地、出行时间、返程地、出行目的等。根据上下文和语境从用户的自然语言输入中解析出相关数据。
                8. 如果输入不完全，尽量使用上下文来推测缺失的信息或提示用户重新输入。
        
                【输出JSON格式】
                {
                  "steps": [
                    {
                      "id": "step1",
                      "skill": "技能名",
                      "input": "参数",
                      "dependsOn": [],
                      "priority": 1
                    }
                  ]
                }
                """, userInput, memoryText, skillText);
                }


}

