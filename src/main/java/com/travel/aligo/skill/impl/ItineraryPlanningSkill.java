package com.travel.aligo.skill.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.memory.facade.MemoryFacade;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.skill.model.SkillResult;
import com.travel.aligo.skill.plugin.SkillPlugin;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Lazy
@SkillPlugin(
        name = "itineraryPlanning",
        description = "生成旅行行程(JSON)"
)
//中间结构化生成层(前端做卡片)
public class ItineraryPlanningSkill implements Skill {

    private final ResilientAiService resilientAiService;
    private final ObjectMapper objectMapper;
    private final MemoryFacade memoryFacade;

    @Override
    public String name() {
        return "itineraryPlanning";
    }

    @Override
    public String description() {
        return "生成旅行行程(JSON)";
    }

    @Override
    public SkillResult execute(String input, ExecutionContext context) {

        try {
            // 当前链路中的上下文数据
            String rag = get(context, "rag_result");
            String event = get(context, "event");
            String searchSummary = get(context, "searchSummary");
            String preference = get(context, "preference");

            // eventDetails 是对象，优先转成 JSON 字符串给模型看
            String eventDetails = toJson(context.get("eventDetails"));

            // 记忆
            String memory = memoryFacade.buildMemoryPrompt(context.getUserId());

            String prompt = buildPrompt(
                    input,
                    event,
                    eventDetails,
                    preference,
                    searchSummary,
                    rag,
                    memory
            );

            String raw = resilientAiService.chat(prompt);

            // JSON解析
            Object json = safeParseJson(raw);

            context.put("itinerary", json);

            return SkillResult.success("itinerary", json);

        } catch (Exception e) {
            return SkillResult.fail("行程生成失败: " + e.getMessage());
        }
    }

    /**
     * 构建行程生成 Prompt
     */
    private String buildPrompt(
            String input,
            String event,
            String eventDetails,
            String preference,
            String searchSummary,
            String rag,
            String memory
    ) {
        return String.format("""
                你是一个专业旅行规划助手，请根据已有上下文生成结构化行程 JSON。

                【用户当前需求】
                %s

                【出行信息】
                %s

                【出行信息详情(JSON)】
                %s

                【用户偏好】
                %s

                【联网搜索结果】
                %s

                【知识库】
                %s

                【用户记忆】
                %s

                【规则】
                1. 只输出 JSON，不要输出任何解释文字
                2. 当前需求优先级最高
                3. 结合出行信息、偏好、搜索结果和知识库生成行程
                4. 如果某些信息缺失，合理留空，不要瞎编
                5. 行程必须结构清晰，按天组织
                6. 每天建议包含上午、下午、晚上三个部分
                7. 如果知识库和搜索结果冲突，以最新、最明确的信息为准

                【JSON结构】
                {
                  "days": [
                    {
                      "day": 1,
                      "title": "标题",
                      "activities": [
                        {
                          "time": "上午/下午/晚上",
                          "name": "地点或活动",
                          "desc": "简要描述"
                        }
                      ]
                    }
                  ]
                }
                """,
                safe(input),
                safe(event),
                safe(eventDetails),
                safe(preference),
                safe(searchSummary),
                safe(rag),
                safe(memory)
        );
    }

    /**
     * JSON 安全解析
     * 如果 LLM 返回的不是合法 JSON，就尝试修复；修复失败则返回 fallback
     */
    private Object safeParseJson(String raw) {
        try {
            return objectMapper.readValue(raw, Object.class);
        } catch (Exception e) {
            try {
                String fixPrompt = """
                        下面内容不是合法 JSON，请修复为合法 JSON，只返回 JSON，不要解释：

                        """ + raw;

                String fixed = resilientAiService.chat(fixPrompt);
                return objectMapper.readValue(fixed, Object.class);

            } catch (Exception ex) {
                return fallback();
            }
        }
    }

    /**
     * 兜底行程
     */
    private Object fallback() {
        return java.util.Map.of(
                "days", java.util.List.of(
                        java.util.Map.of(
                                "day", 1,
                                "title", "行程生成失败",
                                "activities", java.util.List.of(
                                        java.util.Map.of(
                                                "time", "全天",
                                                "name", "请重试",
                                                "desc", "系统生成失败，请重新请求"
                                        )
                                )
                        )
                )
        );
    }

    private String get(ExecutionContext context, String key) {
        Object v = context.get(key);
        return v == null ? "无" : v.toString();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "无";
        }
    }

    private String safe(String s) {
        return (s == null || s.isBlank()) ? "无" : s;
    }
}
