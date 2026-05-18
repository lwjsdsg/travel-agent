package com.travel.aligo.auth.service;

import com.travel.aligo.auth.dto.LoginRequest;
import com.travel.aligo.auth.dto.LoginResponse;
import com.travel.aligo.auth.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("用户名或密码错误"));

        //对比密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("用户名或密码错误");
        }

        //返回jwt令牌
        String token = jwtService.generateToken(user.getId(), user.getUsername());

        return new LoginResponse(token, user.getId(), user.getUsername());
    }
}
