package com.travel.aligo.auth.security;

import lombok.Getter;

@Getter
public class AuthenticatedUser {

    private final String userId;
    private final String username;

    public AuthenticatedUser(String userId, String username) {
        this.userId = userId;
        this.username = username;
    }

}
