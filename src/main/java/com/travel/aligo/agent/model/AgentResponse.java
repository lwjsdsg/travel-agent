package com.travel.aligo.agent.model;

import lombok.Data;

@Data
public class AgentResponse {

    //给用户看的自然语言
    private String answer;
    //给前端渲染的行程json
    private Object itinerary;

}
