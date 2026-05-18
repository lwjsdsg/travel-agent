package com.travel.aligo.skill.impl;

import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import com.travel.aligo.memory.facade.MemoryFacade;
import com.travel.aligo.skill.model.SkillResult;
import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.infrastructure.external.openai.OpenAiServiceImpl;
import com.travel.aligo.memory.longterm.service.PreferenceServiceImpl;
import com.travel.aligo.skill.plugin.SkillPlugin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@Lazy
@SkillPlugin(
        name = "preference",
        description = "从用户输入中提取旅行偏好（酒店、座位、航空公司、餐饮等），并支持智能追加和覆盖操作"
)
public class PreferenceSkill implements Skill {

    @Autowired
    private ResilientAiService resilientAiService;  // 用于调用 OpenAI 服务，提取偏好信息

    @Autowired
    private MemoryFacade memoryFacade;

    @Override
    public String name() {
        return "preference";  // 技能名称
    }

    @Override
    public String description() {
        return "从用户输入中提取旅行偏好（酒店、座位、航空公司、餐饮等），并支持智能追加和覆盖操作";  // 技能描述
    }

    @Override
    public SkillResult execute(String input, ExecutionContext context) {

        // 获取 userId
        String userId = context.getUserId();

        // 通过 OpenAI 提取多个偏好数据
        String prompt = String.format("""
                你是一个智能旅行规划助手，请从以下文本中提取用户的旅行偏好信息。
                偏好包括：座位、酒店、航空公司、餐饮等。
                请以 JSON 数组格式返回多个偏好的键值对，每个偏好包括一个“preferenceKey”和一个“preferenceValue”，以及一个“operationType”字段，表示是“追加”还是“覆盖”。
                如果用户使用「还」、「也」等关键词，"operationType"值为"append"。
                如果用户使用「搬家到」、「改成」等关键词，"operationType"值为"overwrite"。
                返回格式如下：
                [
                  {"preferenceKey": "seatPreference",
                   "preferenceValue": "window seat",
                   "operationType": "append" }
                ]
                你可以根据输入提取任意数量的偏好项，返回结果中每个偏好项都包含偏好键（preferenceKey）、偏好值（preferenceValue）和操作类型（operationType）。
                输入文本：
                %s
                """, input);

        // 调用 OpenAI 获取返回的 JSON 数据
        String extractedInfo = resilientAiService.chat(prompt);

        // 如果 AI 返回的数据无效，则失败
        if (extractedInfo == null || extractedInfo.isEmpty()) {
            return SkillResult.fail("未能从用户输入中提取到有效的旅行偏好信息，请检查输入格式。");
        }

        try {
            // 解析返回的 JSON 数据
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode preferencesArray = objectMapper.readTree(extractedInfo);

            if (!preferencesArray.isArray()) {
                return SkillResult.fail("提取的数据格式不正确，请检查返回值。");
            }

            // 遍历返回的多个偏好项，并存储每一个偏好
            for (JsonNode preferenceNode : preferencesArray) {
                String preferenceKey = preferenceNode.get("preferenceKey").asText();
                String preferenceValue = preferenceNode.get("preferenceValue").asText();
                String operationType = preferenceNode.get("operationType").asText();  // AI 返回的操作类型

                // 根据 AI 返回的操作类型来判断是追加还是覆盖
                if ("overwrite".equalsIgnoreCase(operationType)) {
                    // 执行覆盖操作
                    memoryFacade.overwritePreference(userId, preferenceKey, preferenceValue);
                } else if ("append".equalsIgnoreCase(operationType)) {
                    // 执行追加操作
                    memoryFacade.savePreference(userId, preferenceKey, preferenceValue);
                }
            }

            // 返回成功结果
            return SkillResult.success("preference", "成功提取并处理偏好信息");

        } catch (Exception e) {
            return SkillResult.fail("解析AI返回数据时出错，请检查格式。");
        }
    }
}