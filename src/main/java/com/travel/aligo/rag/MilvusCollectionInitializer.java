package com.travel.aligo.rag;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.DataType;
import io.milvus.param.collection.CreateCollectionParam;
import io.milvus.param.collection.FieldType;
import io.milvus.param.collection.HasCollectionParam;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Milvus 集合初始化器

 * 作用：
 * 1. 启动时检查 Milvus 里是否已经存在知识库 collection
 * 2. 如果不存在，就创建表结构
 * 3. 这个类只负责“建表”，不负责插入数据

 * 说明：
 * - collection 可以理解成 Milvus 里的“表”
 * - 字段定义好以后，后续才能往里面写入向量和文本
 */

@Component
@RequiredArgsConstructor
public class MilvusCollectionInitializer {

    //Milvus 客户端，用来跟 Milvus 服务器通信
    private final MilvusServiceClient client;

    //collection 名称
    private static final String COLLECTION_NAME = "travel_knowledge";

    private static final int VECTOR_DIMENSION = 1536;

    /**
     * Spring 容器初始化完成后自动执行

     * 作用：
     * - 检查 collection 是否存在
     * - 不存在则创建
     */
    @PostConstruct
    public void init() {

        // 先检查 Milvus 里是否已经有这个 collection
        boolean exists = client.hasCollection(
                HasCollectionParam.newBuilder()
                        .withCollectionName(COLLECTION_NAME)
                        .build()
        ).getData();

        if (exists) {
            System.out.println("Collection已存在");
            return;
        }

        FieldType idField = FieldType.newBuilder()
                .withName("id")
                .withDataType(DataType.Int64)
                .withPrimaryKey(true)
                .withAutoID(true)
                .build();

        FieldType docIdField = FieldType.newBuilder()
                .withName("doc_id")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();

        FieldType chunkIdField = FieldType.newBuilder()
                .withName("chunk_id")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();

        FieldType titleField = FieldType.newBuilder()
                .withName("title")
                .withDataType(DataType.VarChar)
                .withMaxLength(128)
                .build();

        FieldType sourceField = FieldType.newBuilder()
                .withName("source")
                .withDataType(DataType.VarChar)
                .withMaxLength(256)
                .build();

        FieldType categoryField = FieldType.newBuilder()
                .withName("category")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();

        FieldType versionField = FieldType.newBuilder()
                .withName("version")
                .withDataType(DataType.VarChar)
                .withMaxLength(64)
                .build();

        FieldType contentField = FieldType.newBuilder()
                .withName("content")
                .withDataType(DataType.VarChar)
                .withMaxLength(4000)
                .build();

        FieldType vectorField = FieldType.newBuilder()
                .withName("embedding")
                .withDataType(DataType.FloatVector)
                .withDimension(VECTOR_DIMENSION)
                .build();

        // 组装 collection 创建参数
        CreateCollectionParam param = CreateCollectionParam.newBuilder()
                .withCollectionName(COLLECTION_NAME)
                .withDescription("差旅知识库")
                .withShardsNum(2)
                .addFieldType(idField)
                .addFieldType(docIdField)
                .addFieldType(chunkIdField)
                .addFieldType(titleField)
                .addFieldType(sourceField)
                .addFieldType(categoryField)
                .addFieldType(versionField)
                .addFieldType(contentField)
                .addFieldType(vectorField)
                .build();

        // 创建 collection
        client.createCollection(param);

        System.out.println("Milvus Collection 创建成功");
    }
}
