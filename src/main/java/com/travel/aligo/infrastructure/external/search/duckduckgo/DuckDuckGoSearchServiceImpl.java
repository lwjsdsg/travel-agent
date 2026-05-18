package com.travel.aligo.infrastructure.external.search.duckduckgo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.infrastructure.external.search.SearchResult;
import com.travel.aligo.infrastructure.external.search.WebSearchService;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class DuckDuckGoSearchServiceImpl implements WebSearchService {

    private final OkHttpClient client;
    private final ObjectMapper objectMapper;

    public DuckDuckGoSearchServiceImpl() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public List<SearchResult> search(String query) {
        try {
            String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://api.duckduckgo.com/?q=" + encodedQuery + "&format=json&no_html=1";

            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "TravelAligoAgent/1.0")
                    .get()
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    return List.of();
                }
                String responseBody = response.body() != null ? response.body().string() : "";
                return parseResults(responseBody);
            }
        } catch (IOException e) {
            return List.of();
        }
    }

    private List<SearchResult> parseResults(String json) {

        List<SearchResult> results = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(json);

            // 获取主要摘要
            String abstractText = root.path("AbstractText").asText();// 获取摘要文本
            String abstractUrl = root.path("AbstractURL").asText();// 获取摘要来源链接
            if (!abstractText.isBlank()) {
                results.add(new SearchResult("摘要信息", abstractText, abstractUrl));
            }

            // 获取直接答案，针对某些可以直接回答的问题（如计算、定义、事实）
            String answer = root.path("Answer").asText();
            if (!answer.isBlank() && results.size() < 5) {
                results.add(new SearchResult("答案", answer, ""));
            }

            // 相关的搜索建议或次要结果
            JsonNode relatedTopics = root.path("RelatedTopics");
            if (relatedTopics.isArray()) {
                for (JsonNode topic : relatedTopics) {
                    String text = topic.path("Text").asText();
                    String url = topic.path("FirstURL").asText();
                    if (!text.isBlank() && results.size() < 5) {
                        String snippet = text.length() > 200 ? text.substring(0, 200) + "..." : text;
                        results.add(new SearchResult("相关信息", snippet, url));
                    }
                }
            }

            return results;

        } catch (Exception e) {
            return results;
        }
    }
}