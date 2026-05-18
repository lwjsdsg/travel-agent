package com.travel.aligo.memory.facade;

import com.travel.aligo.memory.longterm.entity.UserPreference;
import com.travel.aligo.memory.longterm.service.PreferenceServiceImpl;
import com.travel.aligo.memory.shortterm.ShortTermMemoryService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
//两层记忆读写
public class MemoryFacade {

    private final PreferenceServiceImpl preferenceServiceImpl;
    private final ShortTermMemoryService shortTermMemoryService;

    public MemoryFacade(PreferenceServiceImpl preferenceServiceImpl,
                        ShortTermMemoryService shortTermMemoryService) {
        this.preferenceServiceImpl = preferenceServiceImpl;
        this.shortTermMemoryService = shortTermMemoryService;
    }

    //用户发送的消息保存到短期记忆中
    public void saveUserMessage(String userId, String content) {
        shortTermMemoryService.addMessage(userId, "user", content);
    }

    //将AI的回复内容保存到短期记忆中
    public void saveAssistantMessage(String userId, String content) {
        shortTermMemoryService.addMessage(userId, "assistant", content);
    }

    public List<UserPreference> getPreferences(String userId) {
        return preferenceServiceImpl.get(userId);
    }

    public List<String> getRecentMessages(String userId) {
        return shortTermMemoryService.getRecentMessages(userId);
    }

    public void savePreference(String userId, String key, String value) {
        preferenceServiceImpl.append(userId, key, value);
    }

    public void overwritePreference(String userId, String key, String value) {
        preferenceServiceImpl.overwrite(userId, key, value);
    }

    public String buildMemoryPrompt(String userId) {

        StringBuilder sb = new StringBuilder();

        // ===== 长期记忆 =====
        List<UserPreference> prefs = getPreferences(userId);

        if (prefs != null && !prefs.isEmpty()) {
            sb.append("【用户偏好】\n");
            for (UserPreference p : prefs) {

                if (p.getValue() != null && !p.getValue().isBlank()) {

                    sb.append("- ");
                    if (p.getType() != null && !p.getType().isBlank()) {
                        sb.append(p.getType()).append(": ");
                    }
                    sb.append(p.getValue().trim()).append("\n");
                }

            }
        }

        // ===== 短期记忆 =====
        List<String> recent = getRecentMessages(userId);

        if (recent != null && !recent.isEmpty()) {
            sb.append("\n【最近对话】\n");

            for (String msg : recent) {
                if (msg != null && !msg.isBlank()) {
                    sb.append("- ").append(sanitize(msg)).append("\n");
                }
            }
        }

        if (sb.length() == 0) {
            return "暂无用户记忆";
        }

        return sb.toString();
    }

    private String sanitize(String text) {

        if (text == null) {
            return "";
        }

        // 去首尾空格
        String safe = text.trim();

        // 去 markdown 代码块标记
        safe = safe.replaceAll("(?s)```.*?```", ""); // 去整个代码块
        safe = safe.replace("```", "");

        // 去多余换行（压缩）
        safe = safe.replaceAll("\\s+", " ");

        // 防止干扰 JSON
        safe = safe
                .replace("{", "（")
                .replace("}", "）");

        // 长度限制（避免 prompt 爆炸）
        int maxLength = 200;
        if (safe.length() > maxLength) {
            safe = safe.substring(0, maxLength) + "...";
        }

        return safe;
    }
}
