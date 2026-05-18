package com.travel.aligo.skill.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import com.travel.aligo.skill.model.SkillResult;
import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.dto.EventDTO;  // 引入 EventDTO
import com.travel.aligo.infrastructure.external.openai.OpenAiServiceImpl;
import com.travel.aligo.skill.plugin.SkillPlugin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

@Component
@Lazy
@SkillPlugin(
        name = "eventCollection",
        description = "收集用户的出发地、目的地、出行时间、返程地、出行目的等信息"
)
public class EventCollectionSkill implements Skill {

    @Autowired
    private ResilientAiService resilientAiService;

    @Override
    public String name() {
        return "eventCollection";  // 技能名称
    }

    @Override
    public String description() {
        return "收集用户的出发地、目的地、出行时间、返程地、出行目的等信息";  // 技能描述
    }

    @Override
    public SkillResult execute(String input, ExecutionContext context) {
        // 构建 prompt，明确要求 AI 以 JSON 格式返回结果
        String prompt = String.format("""
                你是一个智能旅行规划助手，请从以下文本中提取出出发地、目的地、出行时间、返程地和出行目的等信息。
                如果某些字段缺失，设置默认值为null。
                请以 JSON 格式返回结果，结构如下：
                {
                  "departureCity": "出发地",
                  "destinationCity": "目的地",
                  "departureDate": "出行时间",
                  "returnCity": "返程地",
                  "tripPurpose": "出行目的"
                }
                输入文本：
                %s
                """, input);

        // 调用 OpenAI 服务获取响应
        String extractedInfo = resilientAiService.chat(prompt);

        // 如果AI没有返回有效的结果，则失败
        if (extractedInfo == null || extractedInfo.isEmpty()) {
            return SkillResult.fail("未能从用户输入中提取到有效的旅行信息，请检查输入格式。");
        }

        try {
            EventDTO event = new ObjectMapper().readValue(extractedInfo, EventDTO.class);

            // 如果某些字段缺失，设置默认值（例如："未提供"）
            if (event.getDepartureCity() == null) {
                event.setDepartureCity("未提供");
            }
            if (event.getDestinationCity() == null) {
                event.setDestinationCity("未提供");
            }
            if (event.getDepartureDate() == null) {
                event.setDepartureDate("未提供");
            }
            if (event.getReturnCity() == null) {
                event.setReturnCity("未提供");
            }
            if (event.getTripPurpose() == null) {
                event.setTripPurpose("未提供");
            }

            // 转换出行时间（例如“明天”转换为当前日期加一天）
            String departureDate = event.getDepartureDate();
            if ("明天".equals(departureDate)) {
                event.setDepartureDate(getTomorrowDate());
            }

            // 将 EventDTO 对象存入 ExecutionContext
            context.put("eventDetails", event);

            // 返回成功的结果
            String result = String.format("收集到的信息：\n 出发地：%s\n 目的地：%s\n 出行时间：%s\n 返程地：%s\n 出行目的：%s",
                    event.getDepartureCity(), event.getDestinationCity(), event.getDepartureDate(), event.getReturnCity(), event.getTripPurpose());

            return SkillResult.success("event", result);

        } catch (Exception e) {
            return SkillResult.fail("解析AI返回数据时出错，请检查格式。");
        }
    }

    // 转换“明天”到具体的日期
    private String getTomorrowDate() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, 1);  // 增加一天
        Date tomorrow = calendar.getTime();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(tomorrow);  // 返回“明天”的日期
    }
}