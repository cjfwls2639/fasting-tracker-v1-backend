package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.LoginRequest;
import com.github.cjfwls2639.fastingtracker.dto.LoginResponse;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.service.AuthTokenService;
import com.github.cjfwls2639.fastingtracker.service.UserService;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@RestController
public class AuthController {

    private final UserService userService;
    private final AuthTokenService authTokenService;

    public AuthController(
            UserService userService,
            AuthTokenService authTokenService
    ) {
        this.userService = userService;
        this.authTokenService = authTokenService;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        User user = userService.login(request);
        return authTokenService.issue(user);
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authTokenService.refresh(request.refreshToken())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authTokenService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    public record RefreshTokenRequest(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String refreshToken
    ) {
    }
}