package com.travel.aligo.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import java.util.List;

/**
 * 知识库初始化器

 * 作用：
 * 1. 从外部目录读取知识文件
 * 2. 计算知识库版本
 * 3. 对比 Redis 中保存的版本
 * 4. 版本变化时才重新入库
 */
@Component
@RequiredArgsConstructor
@DependsOn("milvusCollectionInitializer")
@Slf4j
public class KnowledgeInitializer {

    private final KnowledgeFileLoader fileLoader;
    private final KnowledgeIngestService ingestService;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String VERSION_KEY = "rag:kb:version";

    @PostConstruct
    public void init() {

        // 从外部目录加载知识文档
        List<KnowledgeDocument> docs = fileLoader.loadDocuments();

        if (docs.isEmpty()) {
            log.warn("知识目录为空，跳过初始化");
            return;
        }

        // 根据文档内容计算版本号
        String currentVersion = fileLoader.calculateVersion(docs);

        // 读取Redis中保存的旧版本
        String storedVersion = redisTemplate.opsForValue().get(VERSION_KEY);

        // 如果版本一致，说明知识没变，不重复入库
        if (currentVersion.equals(storedVersion)) {
            log.info("知识库已是最新版本，跳过初始化，version={}", currentVersion);
            return;
        }

        log.info("开始初始化知识库，version={}", currentVersion);

        // 写入 Milvus
        ingestService.ingest(docs, currentVersion);

        // 把新版本写入 Redis，供下次启动时判断
        redisTemplate.opsForValue().set(VERSION_KEY, currentVersion);

        log.info("知识库初始化完成，version={}", currentVersion);
    }
}
