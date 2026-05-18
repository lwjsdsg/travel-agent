package com.travel.aligo.infrastructure.external.openai.dto;

import lombok.Data;
import java.util.List;

@Data
public class ChatRequest {

    private String model;
    private List<Message> messages;

    public static ChatRequest build(String prompt) {

        ChatRequest request = new ChatRequest();
        request.setModel("gpt-4o-mini");

        Message message = new Message();
        message.setRole("user");
        message.setContent(prompt);

        request.setMessages(List.of(message));

        return request;
    }
}