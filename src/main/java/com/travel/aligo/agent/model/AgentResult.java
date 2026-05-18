package com.travel.aligo.agent.model;

import lombok.Data;
import java.util.List;

@Data
public class AgentResult {
    private List<StepDecision> steps;
    private String finalAnswer;
}
