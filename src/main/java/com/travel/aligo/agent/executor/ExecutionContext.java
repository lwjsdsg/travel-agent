package com.travel.aligo.agent.executor;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ExecutionContext {

    @Getter
    private final String userId;

    //储存记忆信息
    @Getter
    @Setter
    private String memoryText;

    /**
     * 存储所有 Skill 执行结果
     */
    private final Map<String, Object> results = new ConcurrentHashMap<>();

    public ExecutionContext(String userId) {
        this.userId = userId;
    }

    public void put(String key, Object value) {
        if (key != null && value != null) {
            results.put(key, value);
        }
    }

    public Object get(String key) {
        return results.get(key);
    }

    public Map<String, Object> getAllResults() {
        return results;
    }
}