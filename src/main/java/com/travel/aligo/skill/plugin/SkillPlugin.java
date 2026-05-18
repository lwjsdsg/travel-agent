package com.travel.aligo.skill.plugin;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 技能插件元数据注解

 * 用途：
 * - 标记一个 Skill 是可发现的插件
 * - 提供给 Registry 做元数据扫描
 * - 不需要实例化 Skill 就能拿到名称和描述
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SkillPlugin {

    /**
     * 技能名称，给 registry 查找用
     */
    String name();

    /**
     * 技能描述，给 LLM 看
     */
    String description();


}
