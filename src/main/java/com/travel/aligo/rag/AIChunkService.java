package com.travel.aligo.rag;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.ai.AiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AIChunkService {

    private final AiService aiService;
    private final ObjectMapper objectMapper;

    /**
     * 语义优化切分
     *
     * 说明：
     * 1. 这是可选能力，不建议放在知识库初始化主链路里默认执行
     * 2. 如果文档很短，或者你更看重启动速度，可以直接不用它
     */
    public List<String> optimize(List<String> chunks) {

        List<String> result = new ArrayList<>();

        if (chunks == null || chunks.isEmpty()) {
            return result;
        }

        for (String chunk : chunks) {

            if (chunk == null || chunk.isBlank()) {
                continue;
            }

            try {
                String prompt = String.format("""
                        请对以下文本进行语义切分。
                        
                        要求：
                        1. 每段语义完整
                        2. 每段尽量不超过100字
                        3. 只返回JSON数组，不要输出解释，不要输出markdown
                        
                        格式：
                        ["片段1","片段2"]
                        
                        文本：
                        %s
                        """, chunk);

                String raw = aiService.chat(prompt);
                String json = extractJsonArray(raw);

                JsonNode node = objectMapper.readTree(json);

                if (node.isArray()) {
                    for (JsonNode n : node) {
                        String text = n.asText();
                        if (text != null && !text.isBlank()) {
                            result.add(text.trim());
                        }
                    }
                } else {
                    result.add(chunk);
                }

            } catch (Exception e) {
                result.add(chunk);
            }
        }

        return result;
    }

    private String extractJsonArray(String raw) {
        if (raw == null) {
            return "[]";
        }

        String cleaned = raw.trim();

        cleaned = cleaned.replaceAll("(?s)```json\\s*", "");
        cleaned = cleaned.replaceAll("(?s)```", "");

        int start = cleaned.indexOf('[');
        int end = cleaned.lastIndexOf(']');

        if (start >= 0 && end >= start) {
            return cleaned.substring(start, end + 1);
        }

        return "[]";
    }
}
