package com.travel.aligo.auth.security;

import com.travel.aligo.auth.jwt.JwtClaims;
import com.travel.aligo.auth.jwt.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

//JWT认证过滤器
//在每个请求到达 Controller 之前，拦截并解析 JWT Token
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // 从请求头获取 Authorization
        String header = request.getHeader("Authorization");

        // 检查格式是否正确
        if (header != null && header.startsWith("Bearer ")) {
            // 提取出 token（去掉 "Bearer " 前缀）
            String token = header.substring(7);

            try {
                // 解析token，获取用户信息
                JwtClaims claims = jwtService.parse(token);
                // 把用户信息存到request，供后续使用
                request.setAttribute(
                        "authenticatedUser",
                        new AuthenticatedUser(claims.getUserId(), claims.getUsername())
                );
            } catch (Exception ignored) {
                // token 无效时不抛出到这里，后续由业务层决定是否拒绝
            }
        }

        // 继续执行下一个过滤器或Controller
        filterChain.doFilter(request, response);
    }
}
