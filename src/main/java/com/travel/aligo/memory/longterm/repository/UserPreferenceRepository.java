package com.travel.aligo.memory.longterm.repository;

import com.travel.aligo.memory.longterm.entity.UserPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

//不用写sql了，把数据库行变成Java对象
//long是表的主键类型
public interface UserPreferenceRepository extends JpaRepository<UserPreference, Long> {

    List<UserPreference> findByUserId(String userId);

}