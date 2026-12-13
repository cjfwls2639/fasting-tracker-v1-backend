package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.LoginResponse;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.exception.DuplicateEmailException;
import com.github.cjfwls2639.fastingtracker.service.AuthTokenService;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import com.github.cjfwls2639.fastingtracker.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@ConditionalOnProperty(name = "google.client.id")
public class GoogleAuthController {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final UserService userService;
    private final AuthTokenService authTokenService;

    public GoogleAuthController(
            GoogleTokenVerifier googleTokenVerifier,
            UserService userService,
            AuthTokenService authTokenService
    ) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.userService = userService;
        this.authTokenService = authTokenService;
    }

    @PostMapping("/login/google")
    public LoginResponse login(@Valid @RequestBody GoogleLoginRequest request) {
        GoogleTokenVerifier.Account account = googleTokenVerifier.verify(request.idToken());

        try {
            User user = userService.loginWithGoogle(
                    account.subject(), account.email(), account.nickname()
            );
            return authTokenService.issue(user);
        } catch (DuplicateEmailException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "해당 이메일의 기존 계정으로 로그인해주세요."
            );
        }
    }

    public record GoogleLoginRequest(@NotBlank @Size(max = 8192) String idToken) {
    }
}