package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.LoginResponse;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.github.cjfwls2639.fastingtracker.entity.User;
import org.springframework.dao.DataIntegrityViolationException;

@Service
public class GoogleLinkService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AuthTokenService tokens;

    public GoogleLinkService(UserRepository users, PasswordEncoder passwords,
                             AuthTokenService tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public LoginResponse link(
            GoogleTokenVerifier.Account google,
            String password
    ){
        User user = users.findForGoogleLink(google.email()).orElseThrow(this::invalidCredentials);

        String hash = user.getPassword();

        if (!user.getEmail().equalsIgnoreCase(google.email())
                || hash == null
                || !passwords.matches(password, hash)){
            throw invalidCredentials();
        }

        if (users.findByGoogleSubject(google.subject()).isPresent()
                || !user.linkGoogleIfAbsent(google.subject())){
            throw conflict();
        }

        try {
            users.flush();
        } catch (DataIntegrityViolationException duplicate){
            throw conflict();
        }

        return tokens.issue(user);
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "기존 계정을 확인할 수 없습니다.");
    }

    private ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "이미 연결된 계정이 있어 연동할 수 없습니다.");
    }
}
