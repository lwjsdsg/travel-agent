package com.travel.aligo.rag;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class ChunkService {

    /**
     * 单个 chunk 的最大字符数
     * 这里不要太大，方便后面 embedding 和检索
     */
    private static final int MAX_LEN = 240;

    /**
     * 滑动窗口重叠句子数
     * 让相邻 chunk 保留一点上下文，提升召回质量
     */
    private static final int OVERLAP_SENTENCES = 1;

    //后向断言，不会丢标点
    private static final Pattern SENTENCE_SPLITTER = Pattern.compile("(?<=[。！？；!?])");

    /**
     * 将输入文本切分成多个 chunk

     * 切分过程：
     * 1. 先按句号、感叹号、问号等标点切成句子
     * 2. 再按最大长度 MAX_LEN 组合成 chunk
     * 3. 一部分chunk 之间保留重叠上下文
     *
     * @param text 原始文本
     * @return 切分后的 chunk 列表
     */
    public List<String> split(String text) {

        List<String> result = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return result;
        }

        // 第一步：先把文本切成句子
        List<String> sentences = new ArrayList<>();
        for (String raw : SENTENCE_SPLITTER.split(text)) {
            if (raw != null) {
                String sentence = raw.trim();
                if (!sentence.isBlank()) {
                    sentences.add(sentence);
                }
            }
        }

        if (sentences.isEmpty()) {
            return result;
        }

        // start 表示当前 chunk 从第几句开始
        int start = 0;

        // 只要还有句子没处理完，就继续切
        while (start < sentences.size()) {
            // current 用来拼当前 chunk
            StringBuilder current = new StringBuilder();
            // i 表示当前扫描到哪一句
            int i = start;

            // 尽量把更多句子拼到当前 chunk 里，但不能超过 MAX_LEN
            while (i < sentences.size()) {
                String sentence = sentences.get(i);

                if (current.length() > 0 && current.length() + sentence.length() > MAX_LEN) {
                    break;
                }
                current.append(sentence);
                i++;
            }

            // 如果单句本身就超长，至少保证把它作为一个 chunk 放进去
            if (current.length() == 0 && start < sentences.size()) {
                current.append(sentences.get(start));
                i = start + 1;
            }

            String chunk = current.toString().trim();
            if (!chunk.isBlank()) {
                result.add(chunk);
            }

            // 滑动窗口：保留最后一句做重叠
            int nextStart = Math.max(i - OVERLAP_SENTENCES, start + 1);
            start = Math.min(nextStart, sentences.size());
        }

        return result;
    }
}
