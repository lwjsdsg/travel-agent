package com.travel.aligo.skill.impl;

import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import com.travel.aligo.infrastructure.external.search.SearchResult;
import com.travel.aligo.infrastructure.external.search.WebSearchService;
import com.travel.aligo.infrastructure.external.openai.OpenAiServiceImpl;
import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.skill.model.SkillResult;
import com.travel.aligo.skill.plugin.SkillPlugin;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@Lazy
@RequiredArgsConstructor
@SkillPlugin(
        name = "informationQuery",
        description = "联网搜索实时信息，包括天气、新闻、景点、餐厅等"
)
public class InformationQuerySkill implements Skill {

    private final WebSearchService searchService;
    private final ResilientAiService resilientAiService;

    @Override
    public String name() {
        return "informationQuery";
    }

    @Override
    public String description() {
        return "联网搜索实时信息，包括天气、新闻、景点、餐厅等";
    }

    @Override
    public SkillResult execute(String input, ExecutionContext context) {
        // 提取搜索关键词
        String query = extractQuery(input, context);

        if (query == null || query.isBlank()) {
            return SkillResult.fail("无法提取搜索关键词");
        }

        try {
            // 执行搜索
            List<SearchResult> searchResults = searchService.search(query);

            if (searchResults == null || searchResults.isEmpty()) {
                return SkillResult.fail("未找到相关信息，请尝试其他关键词");
            }

            // 生成摘要
            String summary = generateSummary(query, searchResults);

            if (summary == null || summary.isBlank()) {
                return SkillResult.fail("生成摘要失败");
            }

            // 存储并返回
            context.put("searchSummary", summary);

            return SkillResult.success("searchSummary", summary);

        } catch (Exception e) {
            return SkillResult.fail("搜索失败: " + e.getMessage());
        }
    }

    private String extractQuery(String input, ExecutionContext context) {
        if (input != null && !input.isBlank()) {
            //优先从input里面拿
            return input;
        }
        Object eventDetails = context.get("eventDetails");
        return eventDetails != null ? eventDetails.toString() : null;
    }

    private String generateSummary(String query, List<SearchResult> results) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("基于以下搜索结果回答用户问题，直接给出答案。\n\n");
        prompt.append("问题：").append(query).append("\n\n");
        prompt.append("搜索结果：\n");

        for (int i = 0; i < results.size(); i++) {
            SearchResult r = results.get(i);
            prompt.append(i + 1).append(". ").append(r.getSnippet()).append("\n");
            if (r.getUrl() != null && !r.getUrl().isBlank()) {
                prompt.append("   来源：").append(r.getUrl()).append("\n");
            }
        }

        try {

            return resilientAiService.chat(prompt.toString());

        } catch (Exception e) {
            return null;
        }
    }

}