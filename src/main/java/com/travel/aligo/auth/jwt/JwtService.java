package com.travel.aligo.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
//告诉 Spring：把这个 JwtProperties 类作为配置属性类注册进容器
@EnableConfigurationProperties(JwtProperties.class)
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(String userId, String username) {
        long now = System.currentTimeMillis();
        long exp = now + properties.getExpirationMillis();

        return Jwts.builder()
                .setSubject(username)
                .claim("userId", userId)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(exp))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public JwtClaims parse(String token) {
        Claims claims = Jwts.parserBuilder()// 创建解析器的构建器
                .setSigningKey(key)// 设置签名密钥（验证 token 是否被篡改）
                .build()
                .parseClaimsJws(token)// 解析 JWT，同时验证签名
                .getBody();// 获取JWT实际存储数据的地方

        //包装成 JwtClaims
        return new JwtClaims(
                claims.get("userId", String.class), // 取出自定义字段 "userId"
                claims.getSubject(), // 取出 Subject（存的是 username）
                claims.getIssuedAt().getTime(), // 签发时间
                claims.getExpiration().getTime() // 过期时间
        );
    }
}
