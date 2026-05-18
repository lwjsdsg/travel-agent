package com.travel.aligo.skill.registry;

import com.travel.aligo.skill.model.Skill;
import com.travel.aligo.skill.plugin.SkillManifest;
import com.travel.aligo.skill.plugin.SkillPlugin;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.beans.factory.config.BeanDefinition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lazy Skill Registry

 * 作用：
 * 1. 启动时只扫描技能元数据，不实例化 Skill
 * 2. 意图识别阶段只暴露 metadata
 * 3. 真正执行时才按需从 Spring 容器获取 Bean

 */

@Component
@RequiredArgsConstructor
public class SkillRegistry {

    private final ApplicationContext applicationContext;

    /**
     * 技能元数据索引：skillName -> manifest
     */
    private final Map<String, SkillManifest> manifestMap = new LinkedHashMap<>();

    /**
     * 懒加载后的实例缓存：skillName -> Skill bean
     */
    private final Map<String, Skill> loadedSkillCache = new ConcurrentHashMap<>();

    /**
     * 技能扫描根包
     */
    @Value("${aligo.skills.base-package:com.travel.aligo.skill.impl}")
    private String basePackage;

    /**
     * 启动后自动扫描元数据
     */
    @PostConstruct
    public void init() {
        scanAndRegister();
    }

    /**
     * 扫描并注册技能插件元数据

     * 作用：
     * 1. 扫描指定包下所有带 @SkillPlugin 注解的类
     * 2. 读取这些类的元数据，但不实例化对象
     * 3. 把技能信息注册到 manifestMap 中，供后续意图识别和懒加载使用

     * 说明：
     * - 这里使用的是 Spring 的类路径扫描器
     * - 它只负责“发现类”，不会创建 Bean
     * - 真正创建 Skill 实例是在 getSkill() 的时候
     */
    private void scanAndRegister() {

        // 创建一个类扫描器
        // false 表示：不使用默认过滤器，只使用我们自己加的过滤器
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);

        // 只扫描带有 @SkillPlugin 注解的类
        scanner.addIncludeFilter(new AnnotationTypeFilter(SkillPlugin.class));

        // 扫描 basePackage 包下所有符合条件的类
        Set<BeanDefinition> candidates = scanner.findCandidateComponents(basePackage);

        // 遍历每一个扫描到的候选类
        for (BeanDefinition candidate : candidates) {

            // 获取类的全限定名，比如：
            // com.travel.aligo.skill.impl.RagKnowledgeSkill
            String className = candidate.getBeanClassName();

            // 如果类名为空，直接跳过
            if (className == null || className.isBlank()) {
                continue;
            }

            try {
                // 这里只是加载 Class，不会实例化对象
                Class<?> rawClass = Class.forName(className);

                // 如果这个类不是 Skill 接口的实现类，直接跳过
                if (!Skill.class.isAssignableFrom(rawClass)) {
                    continue;
                }

                // 把普通 Class 转成 Skill 的子类 Class
                @SuppressWarnings("unchecked")
                Class<? extends Skill> skillClass = (Class<? extends Skill>) rawClass;

                // 读取类上的 @SkillPlugin 注解
                SkillPlugin plugin = skillClass.getAnnotation(SkillPlugin.class);

                // 如果没找到注解，跳过
                if (plugin == null) {
                    continue;
                }

                // 规范化技能名，统一转成小写
                String name = normalize(plugin.name());

                // 这里只保存 metadata，不创建 skill 实例
                SkillManifest manifest = SkillManifest.builder()
                        .name(plugin.name())
                        .description(plugin.description())
                        .className(skillClass.getName())
                        .skillClass(skillClass)
                        .build();

                // 注册到内存索引中
                // key 是技能名的小写形式
                manifestMap.put(name, manifest);

            } catch (Exception e) {
                // 扫描或加载失败时，直接抛出异常
                throw new RuntimeException("扫描技能失败: " + className, e);
            }
        }

    }


    /**
     * 按名称获取技能实例
     * 这里才真正实例化 Bean
     */
    public Skill getSkill(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Skill name cannot be null or blank");
        }

        String key = normalize(name);

        //懒加载后的实例缓存
        Skill cached = loadedSkillCache.get(key);
        if (cached != null) {
            return cached;
        }

        //技能元数据索引
        SkillManifest manifest = manifestMap.get(key);
        if (manifest == null) {
            throw new RuntimeException("技能不存在: " + name);
        }

        Skill skill = applicationContext.getBean(manifest.getSkillClass());
        loadedSkillCache.put(key, skill);
        return skill;
    }

    /**
     * 构建给 AI 看的技能描述
     * 这里只输出元数据，不触发实例加载
     */
    public String buildSkillPrompt() {
        StringBuilder sb = new StringBuilder();
        for (SkillManifest manifest : manifestMap.values()) {
            sb.append(manifest.toPromptLine()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 当前已注册技能数量
     */
    public int size() {
        return manifestMap.size();
    }

    private String normalize(String name) {
        return name.toLowerCase(Locale.ROOT).trim();
    }
}
