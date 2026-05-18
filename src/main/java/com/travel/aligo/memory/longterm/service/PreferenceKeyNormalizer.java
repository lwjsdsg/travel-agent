package com.travel.aligo.memory.longterm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.infrastructure.external.openai.OpenAiServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class PreferenceKeyNormalizer {

    private final OpenAiServiceImpl openAiService;
    private final ObjectMapper objectMapper;

    public PreferenceKeyNormalizer(OpenAiServiceImpl openAiService) {
        this.openAiService = openAiService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 将原始偏好 key 标准化为系统内部 key
     * @param rawKey 原始 key（可能来自 AI 提取或用户输入）
     * @return 标准化后的 key
     */
    public String normalize(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return "unknown";
        }

        String prompt = String.format("""
            你是一个旅行偏好管理系统，需要将用户偏好的类型标准化为系统内部标准key。

            【系统标准key列表】
            - hotelBrand: 酒店品牌（如：希尔顿、万豪、汉庭、如家）
            - airline: 航空公司（如：国航、东航、南航）
            - seatPreference: 座位偏好（如：靠窗、过道、前排）
            - roomType: 房型偏好（如：大床房、双床房、套房）
            - foodPreference: 餐饮偏好（如：素食、清真、无糖）
            - transportPreference: 交通偏好（如：地铁、打车、自驾）
            - budgetLevel: 预算等级（如：经济型、舒适型、豪华型）
            - custom: 自定义偏好（无法匹配上述任何类型时使用）

            【任务】
            将用户输入的偏好类型「%s」映射到最合适的系统标准key。

            【输出格式】
            只返回一个标准key，不要输出任何解释。例如：hotelBrand

            【示例】
            输入：酒店 → 输出：hotelBrand
            输入：hotel → 输出：hotelBrand
            输入：住宿 → 输出：hotelBrand
            输入：汉庭 → 输出：hotelBrand
            输入：座位 → 输出：seatPreference
            输入：seat → 输出：seatPreference
            输入：航空公司 → 输出：airline
            输入：airline → 输出：airline
            输入：吃的 → 输出：foodPreference
            输入：预算 → 输出：budgetLevel
            输入：其他未知内容 → 输出：custom
            """, rawKey);

        try {
            String response = openAiService.chat(prompt);
            String normalized = extractKeyFromResponse(response);
            return normalized != null ? normalized : "custom";
        } catch (Exception e) {
            return "custom";
        }
    }

    private String extractKeyFromResponse(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }

        String trimmed = response.trim().toLowerCase();

        // 去掉可能的引号、换行等
        trimmed = trimmed.replaceAll("[\"']", "").replaceAll("\\s", "");

        // 验证是否是有效key
        if (trimmed.matches("(hotelBrand|airline|seatPreference|roomType|foodPreference|transportPreference|budgetLevel|custom)")) {
            return trimmed;
        }

        return null;
    }
}