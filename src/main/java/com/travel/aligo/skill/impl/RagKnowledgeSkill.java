package com.travel.aligo.skill.impl;

import com.travel.aligo.ai.AiService;
import com.travel.aligo.agent.executor.ExecutionContext;
import com.travel.aligo.infrastructure.external.openai.ResilientAiService;
import com.travel.aligo.rag.MilvusService;
import com.travel.aligo.rag.RagHit;
import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.skill.model.SkillResult;
import com.travel.aligo.skill.plugin.SkillPlugin;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Lazy
@SkillPlugin(
        name = "ragKnowledge",
        description = "查询企业差旅知识库并基于知识生成回答"
)
public class RagKnowledgeSkill implements Skill {

    private final ResilientAiService resilientAiService;
    private final MilvusService milvusService;

    @Override
    public String name() {
        return "ragKnowledge";
    }

    @Override
    public String description() {
        return "查询企业差旅知识库并基于知识生成回答";
    }

    @Override
    public SkillResult execute(String input, ExecutionContext context) {

        try {
            //转成向量
            List<Float> vector = resilientAiService.embedding(input);
            //Milvus 里做相似度检索
            List<RagHit> hits = milvusService.search(vector, 3);

            //如果没有检索到结果，写入默认兜底信息
            if (hits == null || hits.isEmpty()) {
                context.put("rag_result", "无相关政策");
                context.put("rag_sources", List.of());
                return SkillResult.text("未找到相关政策");
            }

            //把命中的知识片段拼成给大模型看的上下文块,包含标题、来源、分类、正文
            String result = hits.stream()
                    .map(RagHit::toPromptBlock)
                    .collect(Collectors.joining("\n\n"));

            //写入上下文
            context.put("rag_result", result);
            //保留结构化来源，方便追溯
            context.put("rag_sources", hits);

            return SkillResult.success("rag_result", result);

        } catch (Exception e) {
            return SkillResult.fail("RAG执行失败: " + e.getMessage());
        }
    }
}
