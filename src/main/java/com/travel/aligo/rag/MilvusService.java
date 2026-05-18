package com.travel.aligo.rag;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.MetricType;
import io.milvus.param.dml.SearchParam;
import io.milvus.response.SearchResultsWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MilvusService {

    private final MilvusServiceClient client;

    @Value("${milvus.collection}")
    private String collectionName;

    /**
     * 向量搜索
     */
    public List<RagHit> search(List<Float> vector, int topK) {

        if (vector == null || vector.isEmpty() || topK <= 0) {
            return Collections.emptyList();
        }

        //使用余弦相似度,构造Milvus检索参数,返回字段包含文档元数据和正文
        SearchParam param = SearchParam.newBuilder()
                .withCollectionName(collectionName)
                .withMetricType(MetricType.COSINE)
                .withTopK(topK)
                .withVectors(Collections.singletonList(vector))
                .withVectorFieldName("embedding")
                .withOutFields(Arrays.asList(
                        "doc_id",
                        "chunk_id",
                        "title",
                        "source",
                        "category",
                        "version",
                        "content"
                ))
                .build();

        // 执行向量检索
        var response = client.search(param);

        if (response == null || response.getData() == null || response.getData().getResults() == null) {
            return Collections.emptyList();
        }

        // 使用 Milvus 的结果包装器读取返回数据
        SearchResultsWrapper wrapper = new SearchResultsWrapper(response.getData().getResults());
        List<RagHit> results = new ArrayList<>();

        // 遍历 topK 个结果，逐条转换成 RagHit
        for (int i = 0; i < topK; i++) {
            try {
                Object rowObj = wrapper.getRowRecords(i);
                // 如果这一行不是 Map，说明结果格式不符合预期，跳过
                if (!(rowObj instanceof Map<?, ?> rawMap)) {
                    continue;
                }

                @SuppressWarnings("unchecked")
                Map<String, Object> row = (Map<String, Object>) rawMap;

                // 把 Milvus 返回的一行数据转成业务对象
                RagHit hit = RagHit.builder()
                        .docId(text(row.get("doc_id")))
                        .chunkId(text(row.get("chunk_id")))
                        .title(text(row.get("title")))
                        .source(text(row.get("source")))
                        .category(text(row.get("category")))
                        .version(text(row.get("version")))
                        .content(text(row.get("content")))
                        .build();

                if (hit.getContent() != null && !hit.getContent().isBlank()) {
                    results.add(hit);
                }
            } catch (Exception ignore) {
                // 单条结果解析失败时直接跳过，避免影响整体返回(不用写continue，自己会进入下一个循环)
            }
        }

        return results;
    }

    private String text(Object value) {
        return value == null ? "" : value.toString();
    }
}
