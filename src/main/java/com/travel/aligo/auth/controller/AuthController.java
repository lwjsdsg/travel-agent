package com.travel.aligo.auth.controller;

import com.travel.aligo.auth.dto.LoginRequest;
import com.travel.aligo.auth.dto.LoginResponse;
import com.travel.aligo.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

}
