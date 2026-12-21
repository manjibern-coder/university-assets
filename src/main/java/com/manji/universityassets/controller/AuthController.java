package com.manji.universityassets.controller;

import com.manji.universityassets.common.R;
import com.manji.universityassets.dto.LoginRequest;
import com.manji.universityassets.dto.LoginResponse;
import com.manji.universityassets.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<LoginResponse> login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
