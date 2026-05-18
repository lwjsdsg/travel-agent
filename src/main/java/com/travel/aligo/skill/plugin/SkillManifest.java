package com.travel.aligo.skill.plugin;

import com.travel.aligo.skill.model.Skill;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;


/**
 * 技能清单，只保存元数据，不负责执行
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillManifest {

    /**
     * 技能名称
     */
    private String name;

    /**
     * 技能描述
     */
    private String description;

    /**
     * 技能实现类名
     */
    private String className;

    /**
     * 技能实现类
     * 这里只保存 Class，不会实例化对象
     */
    private Class<? extends Skill> skillClass;


    public String toPromptLine() {
        return "- " + name + "：" + description;
    }
}
