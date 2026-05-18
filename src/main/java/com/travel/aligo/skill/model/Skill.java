package com.travel.aligo.skill.model;

import com.travel.aligo.agent.executor.ExecutionContext;

public interface Skill {
    //技能名
    String name();
    //给ai理解
    String description();
    //执行
    SkillResult execute(String input, ExecutionContext context);

}
