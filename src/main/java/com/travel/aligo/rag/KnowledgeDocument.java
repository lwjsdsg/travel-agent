package com.travel.aligo.rag;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 单篇知识文档
 *
 * 说明：
 * - 这是初始化时从外部文件加载出来的数据结构
 * - 后面会被切分、向量化、写入 Milvus
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeDocument {

    /**
     * 文档ID
     */
    private String docId;

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文档来源
     * 例如：data/knowledge/reimbursement/ticket.md
     */
    private String source;

    /**
     * 分类
     * 例如：reimbursement、policy
     */
    private String category;

    /**
     * 文档正文
     */
    private String content;
}
