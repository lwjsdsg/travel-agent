package com.travel.aligo.agent.prompt;

import org.springframework.stereotype.Component;

//把用户输入包装成“让ai提取长期记忆”的prompt
@Component
public class MemoryExtractPromptBuilder {

    public String build(String userInput) {
        return """
           你是一个信息提取器。
           
           从用户输入中提取“长期记忆”。
           
           规则：
           1. 只提取稳定信息（偏好、习惯）
           2. 不要提取一次性行为
           3. 如果没有，返回 type=none
           
           输出JSON：
           {
             "type": "preference",
             "key": "food",
             "value": "喜欢日料"
           }
           
           用户输入：
           """ + userInput;
    }
}
