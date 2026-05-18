package com.travel.aligo.rag;

import com.travel.aligo.ai.AiService;
import io.milvus.client.MilvusServiceClient;
import io.milvus.param.dml.InsertParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class KnowledgeIngestService {

    private final MilvusServiceClient client;
    private final AiService aiService;
    private final ChunkService chunkService;

    private static final String COLLECTION = "travel_knowledge";

    public void ingest(List<KnowledgeDocument> docs, String version) {

        if (docs == null || docs.isEmpty()) {
            return;
        }

        List<String> docIds = new ArrayList<>();
        List<String> chunkIds = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        List<String> sources = new ArrayList<>();
        List<String> categories = new ArrayList<>();
        List<String> versions = new ArrayList<>();
        List<String> contents = new ArrayList<>();
        List<List<Float>> vectors = new ArrayList<>();

        for (KnowledgeDocument doc : docs) {
            if (doc == null || doc.getContent() == null || doc.getContent().isBlank()) {
                continue;
            }

            String docId = doc.getDocId();
            if (docId == null || docId.isBlank()) {
                docId = UUID.randomUUID().toString();
            }

            //滑动窗口切分文档
            List<String> chunks = chunkService.split(doc.getContent());

            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                if (chunk == null || chunk.isBlank()) {
                    continue;
                }

                docIds.add(docId);
                chunkIds.add(docId + "-c" + (i + 1));
                titles.add(safe(doc.getTitle()));
                sources.add(safe(doc.getSource()));
                categories.add(safe(doc.getCategory()));
                versions.add(version);
                contents.add(chunk);
                vectors.add(aiService.embedding(chunk));
            }
        }

        if (contents.isEmpty()) {
            System.out.println("没有可写入的知识块");
            return;
        }

        //插入到"travel_knowledge"向量数据库
        List<InsertParam.Field> fields = new ArrayList<>();
        fields.add(new InsertParam.Field("doc_id", docIds));
        fields.add(new InsertParam.Field("chunk_id", chunkIds));
        fields.add(new InsertParam.Field("title", titles));
        fields.add(new InsertParam.Field("source", sources));
        fields.add(new InsertParam.Field("category", categories));
        fields.add(new InsertParam.Field("version", versions));
        fields.add(new InsertParam.Field("content", contents));
        fields.add(new InsertParam.Field("embedding", vectors));

        InsertParam param = InsertParam.newBuilder()
                .withCollectionName(COLLECTION)
                .withFields(fields)
                .build();

        client.insert(param);

        System.out.println("插入完成，chunk数量: " + contents.size());
    }

    private String safe(String value) {
        return (value == null || value.isBlank()) ? "无" : value;
    }
}
