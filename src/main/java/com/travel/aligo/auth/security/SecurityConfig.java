package com.travel.aligo.auth.security;

import com.travel.aligo.auth.jwt.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置

 * 作用：
 * 1. 关闭默认的表单登录和 Session 机制
 * 2. 使用 JWT 作为无状态认证方式
 * 3. 放行登录接口，其他接口都需要认证
 * 4. 注册 JWT 过滤器，在请求进入业务层前解析 token
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * JWT 服务
     * 用于生成和解析 token
     */
    private final JwtService jwtService;

    public SecurityConfig(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * 安全过滤链

     * 这里定义请求的认证规则：
     * - /auth/login 允许匿名访问
     * - 其他接口默认需要登录，Spring Security自动保护所有接口
     * - 使用无状态模式，不依赖 Session
     * - 在用户名密码过滤器之前插入 JWT 过滤器
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // 关闭 CSRF，JWT认证，token在请求头，天然防止CSRF攻击
                .csrf(csrf -> csrf.disable())
                // 使用无状态会话：每次请求都靠 JWT，不保存 Session
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 接口访问权限控制
                .authorizeHttpRequests(auth -> auth
                        // 登录接口放行
                        .requestMatchers("/auth/login").permitAll()
                        // 其他接口都需要认证
                        .anyRequest().authenticated()
                )
                // 在用户名密码认证过滤器之前，加上 JWT 解析过滤器
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /**
     * 密码加密器

     * 用 BCrypt 保存数据库密码：
     * - 存储的是 hash，不是明文
     * - 登录时用 matches() 校验
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
