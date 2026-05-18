package com.travel.aligo.rag;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagHit {

    private String docId;
    private String chunkId;
    private String title;
    private String source;
    private String category;
    private String version;
    private String content;

    public String toPromptBlock() {
        return """
                【标题】%s
                【来源】%s
                【分类】%s
                【内容】%s
                """.formatted(
                safe(title),
                safe(source),
                safe(category),
                safe(content)
        ).trim();
    }

    public String toCitationLine() {
        return String.format("%s | %s | %s", safe(title), safe(source), safe(chunkId));
    }

    private String safe(String value) {
        return (value == null || value.isBlank()) ? "无" : value;
    }
}
