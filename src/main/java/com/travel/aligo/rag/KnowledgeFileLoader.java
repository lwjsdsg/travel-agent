package com.travel.aligo.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

/**
 * 外部知识文件加载器

 * 作用：
 * 1. 从 data/knowledge 目录读取知识文件
 * 2. 支持递归扫描子目录
 * 3. 从文件名和目录名生成文档元数据
 * 4. 顺便计算知识库版本 hash
 */
@Component
public class KnowledgeFileLoader {

    @Value("${aligo.knowledge.base-dir:data/knowledge}")
    private String baseDir;

    /**
     * 加载全部知识文档
     */
    public List<KnowledgeDocument> loadDocuments() {

        List<KnowledgeDocument> docs = new ArrayList<>();

        Path root = Path.of(baseDir);
        if (!Files.exists(root)) {
            return docs;
        }

        //递归遍历root目录下所有路径
        try (Stream<Path> paths = Files.walk(root)) {
            //筛选，去掉目录，只保留文件
            paths.filter(Files::isRegularFile)
                    .filter(this::isKnowledgeFile)
                    .forEach(path -> {
                        try {
                            //读取文件
                            docs.add(readDocument(root, path));
                        } catch (Exception e) {
                            throw new RuntimeException("读取知识文件失败: " + path, e);
                        }
                    });
        } catch (IOException e) {
            throw new RuntimeException("扫描知识目录失败: " + baseDir, e);
        }

        return docs;
    }

    /**
     * 计算当前知识库版本
     * 版本变化的依据：
     * - 文件相对路径
     * - 文件内容

     * 使用哈希构造器，只要文件变了，hash就会变
     */
    public String calculateVersion(List<KnowledgeDocument> docs) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            for (KnowledgeDocument doc : docs) {
                updateDigest(digest, doc.getDocId());
                updateDigest(digest, doc.getTitle());
                updateDigest(digest, doc.getSource());
                updateDigest(digest, doc.getCategory());
                updateDigest(digest, doc.getContent());
                updateDigest(digest, "\n---\n");
            }

            return HexFormat.of().formatHex(digest.digest());

        } catch (Exception e) {
            throw new RuntimeException("计算知识库版本失败", e);
        }
    }

    private boolean isKnowledgeFile(Path path) {
        //只保留这两类文件
        String name = path.getFileName().toString().toLowerCase();
        return name.endsWith(".md") || name.endsWith(".txt");
    }

    private KnowledgeDocument readDocument(Path root, Path file) throws IOException {
        //读取文件内容
        String content = Files.readString(file, StandardCharsets.UTF_8).trim();
        //计算相对路径
        String relative = root.relativize(file).toString().replace("\\", "/");
        //从相对路径里提取分类
        String category = extractCategory(relative);
        //提取标题
        String title = extractTitle(content, file.getFileName().toString());
        //设置来源
        String source = relative;
        //生成唯一ID
        String docId = "doc-" + shortHash(relative+content);

        return KnowledgeDocument.builder()
                .docId(docId)
                .title(title)
                .source(source)
                .category(category)
                .content(content)
                .build();
    }

    /**
     * 从相对路径里提取分类
     * 例如：
     * reimbursement/ticket.md -> reimbursement
     * policy/faq.md -> policy
     */
    private String extractCategory(String relativePath) {
        String normalized = relativePath.replace("\\", "/");
        int slash = normalized.indexOf('/');
        if (slash > 0) {
            return normalized.substring(0, slash);
        }
        return "general";
    }

    /**
     * 取标题：
     * 1. 优先取 Markdown 第一行 # 标题
     * 2. 没有标题就用文件名
     */
    private String extractTitle(String content, String fileName) {
        if (content != null) {
            for (String line : content.split("\\R")) {
                String trimmed = line.trim();
                if (trimmed.startsWith("#")) {
                    return trimmed.replaceFirst("^#+\\s*", "").trim();
                }
            }
        }

        return fileName.replaceAll("\\.(md|txt)$", "");
    }

    private String shortHash(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes, 0, 8);
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    private void updateDigest(MessageDigest digest, String value) {
        String safe = value == null ? "" : value;
        digest.update(safe.getBytes(StandardCharsets.UTF_8));
    }
}
