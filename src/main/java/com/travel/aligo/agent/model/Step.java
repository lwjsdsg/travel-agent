package com.travel.aligo.agent.model;

import lombok.Data;

import java.util.List;

@Data
public class Step {

        //如step1,step2
        private String id;

        private String skill;

        //传给skill的参数
        private String input;

        //依赖，String为步骤id
        private List<String> dependsOn;

        //执行优先级
        private int priority;

}
