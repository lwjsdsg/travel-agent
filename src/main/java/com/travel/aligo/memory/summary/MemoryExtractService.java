package com.travel.aligo.memory.summary;

import com.travel.aligo.ai.AiService;
import com.travel.aligo.ai.parser.AiJsonParser;
import com.travel.aligo.agent.prompt.MemoryExtractPromptBuilder;
import com.travel.aligo.memory.longterm.dto.MemoryExtractResult;
import com.travel.aligo.memory.longterm.service.PreferenceServiceImpl;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemoryExtractService {

    private static final Logger log = LoggerFactory.getLogger(MemoryExtractService.class);

    private final AiService aiService;
    private final MemoryExtractPromptBuilder promptBuilder;
    private final AiJsonParser aiJsonParser;
    private final PreferenceServiceImpl preferenceServiceImpl;


    public void extractAndSave(String userId, String text) {

        if (userId == null || userId.isBlank() || text == null || text.isBlank()) {
            return;
        }

        try {

            String prompt = promptBuilder.build(text);

            String raw = aiService.chat(prompt);

            MemoryExtractResult result = aiJsonParser.parse(raw, MemoryExtractResult.class);

            if (!"preference".equalsIgnoreCase(result.getType())) {
                return;
            }

            String key = trimToNull(result.getKey());
            String value = trimToNull(result.getValue());

            if (key == null || value == null || value.length() < 2) {
                return;
            }

            preferenceServiceImpl.save(userId, key, value);

        } catch (Exception e) {
            log.warn("记忆提取失败, userId={}", userId, e);
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }
}