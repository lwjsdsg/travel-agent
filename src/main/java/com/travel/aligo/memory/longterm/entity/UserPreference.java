package com.travel.aligo.memory.longterm.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

//告诉spring这个表长什么样
@Entity
@Table(name = "user_preference")
@Data
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // 主键

    private String userId;
    private String type;
    private String value;
    private LocalDateTime updateTime;


}
