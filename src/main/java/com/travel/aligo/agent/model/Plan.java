package com.travel.aligo.agent.model;

import com.travel.aligo.agent.executor.ExecutionContext;
import lombok.Data;
import java.util.List;

@Data
public class Plan {

    private List<Step> steps;

    private ExecutionContext executionContext;

}

