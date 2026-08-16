package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.LoginRequest;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/login")
public class AuthController {

    private final UserService userService;
    private final JwtProvider jwtProvider;

    public AuthController(
            UserService userService,
            JwtProvider jwtProvider
    ) {
        this.userService = userService;
        this.jwtProvider = jwtProvider;
    }

    @PostMapping
    public String login(@Valid @RequestBody LoginRequest request) {
        User user = userService.login(request);

        return jwtProvider.createToken(user.getId());
    }
}