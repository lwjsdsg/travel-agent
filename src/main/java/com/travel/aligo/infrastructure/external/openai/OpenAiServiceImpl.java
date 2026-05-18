package com.travel.aligo.infrastructure.external.openai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.aligo.ai.AiService;
import com.travel.aligo.infrastructure.external.openai.dto.ChatRequest;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class OpenAiServiceImpl implements AiService {

    private static final MediaType JSON = MediaType.parse("application/json");

    private final ObjectMapper objectMapper;
    private final OkHttpClient client;
    private final String apiKey;
    private final String apiUrl;

    public OpenAiServiceImpl(
            ObjectMapper objectMapper,
            @Value("${openai.api.key}") String apiKey,
            @Value("${openai.api.url}") String apiUrl
    ) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public String chat(String prompt) {
        try {
            // 构建请求对象
            ChatRequest requestObj = ChatRequest.build(prompt);
            //通过反射读取对象的字段（getter方法或直接读字段），然后按照 JSON 格式拼接成字符串
            String json = objectMapper.writeValueAsString(requestObj);

            RequestBody body = RequestBody.create(json, JSON);

            Request request = new Request.Builder()
                    .url(apiUrl+"/chat/completions")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            try (Response response = client.newCall(request).execute()) {

                // 非 2xx 直接视为调用失败
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "";
                    int code = response.code();

                    // 429、5xx 抛出，交给上层重试
                    if (ApiResponseClassifier.isRetryableStatus(code)) {
                        throw AiException.retryable("OpenAI调用失败，HTTP " + code + " " + errorBody, code);
                    }

                    // 其他错误直接失败
                    throw AiException.nonRetryable("OpenAI调用失败，HTTP " + code + " " + errorBody, code);
                }

                // 响应体不能为空
                if (response.body() == null) {
                    throw AiException.nonRetryable("响应体为空", -1);
                }

                // 返回原始响应字符串
                return response.body().string();
            }
        } catch (IOException e) {
            // 网络异常可重试
            throw AiException.retryable("调用OpenAI失败: " + e.getMessage(), e);
        } catch (AiException e) {
            // 已经是我们定义好的业务异常，直接抛出
            throw e;
        } catch (Exception e) {
            // 其他异常按不可重试处理
            throw AiException.nonRetryable("调用OpenAI失败: " + e.getMessage(), e);
        }
    }

    @Override
    //向量化
    public List<Float> embedding(String text) {
        try {
            Map<String, Object> map = new HashMap<>();
            map.put("model", "text-embedding-3-small");
            map.put("input", text);

            String json = objectMapper.writeValueAsString(map);

            Request request = new Request.Builder()
                    .url(apiUrl + "/embeddings")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .post(RequestBody.create(json, JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {

                if (!response.isSuccessful()) {
                    int code = response.code();
                    String errorBody = response.body() != null ? response.body().string() : "";

                    if (ApiResponseClassifier.isRetryableStatus(code)) {
                        throw AiException.retryable("embedding失败，HTTP " + code + " " + errorBody, code);
                    }
                    throw AiException.nonRetryable("embedding失败，HTTP " + code + " " + errorBody, code);
                }

                if (response.body() == null) {
                    throw AiException.nonRetryable("embedding响应体为空", -1);
                }

                String body = response.body().string();
                JsonNode root = objectMapper.readTree(body);
                JsonNode arr = root.get("data").get(0).get("embedding");

                List<Float> vector = new ArrayList<>();
                for (JsonNode n : arr) {
                    vector.add((float) n.asDouble());
                }

                return vector;
            }

        } catch (IOException e) {
            throw AiException.retryable("embedding调用失败: " + e.getMessage(), e);
        } catch (AiException e) {
            throw e;
        } catch (Exception e) {
            throw AiException.nonRetryable("embedding异常: " + e.getMessage(), e);
        }
    }
}