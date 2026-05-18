package com.travel.aligo.memory.shortterm;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class ShortTermMemoryService {

    private final RedisTemplate<String, String> redisTemplate;

    // 每个用户最多保存多少条对话
    private static final int MAX_SIZE = 20;

    public ShortTermMemoryService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     *   添加一条对话
     * role: user / assistant
     */
    public void addMessage(String userId, String role, String content) {

        String key = buildKey(userId);

        // 格式统一,后面AI要读
        String message = role + ": " + content;

        // 放入列表右侧（最新在后）
        redisTemplate.opsForList().rightPush(key, message);

        //控制长度，size(key)返回列表中元素的数量
        Long size = redisTemplate.opsForList().size(key);
        if (size != null && size > MAX_SIZE) {
            redisTemplate.opsForList().leftPop(key);
        }
    }

    /**
     *  获取最近对话（给AI用）
     */
    public List<String> getRecentMessages(String userId) {

        String key = buildKey(userId);

        List<String> list = redisTemplate.opsForList()
                .range(key, -10, -1); // 最近10条

        return list != null ? list : new ArrayList<>();
    }

    /**
     *  Redis Key 统一管理
     */
    private String buildKey(String userId) {
        return "chat:memory:" + userId;
    }

}