package com.travel.aligo.auth.jwt;

import lombok.Getter;

@Getter
public class JwtClaims {

    private final String userId;
    private final String username;
    private final long issuedAt;
    private final long expiresAt;

    public JwtClaims(String userId, String username, long issuedAt, long expiresAt) {
        this.userId = userId;
        this.username = username;
        // 签发时间
        this.issuedAt = issuedAt;
        // 过期时间
        this.expiresAt = expiresAt;
    }

}
