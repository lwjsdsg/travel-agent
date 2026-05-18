package com.travel.aligo.infrastructure.external.openai.dto;

import lombok.Data;

@Data
public class Message {

    private String role;
    private String content;

}
