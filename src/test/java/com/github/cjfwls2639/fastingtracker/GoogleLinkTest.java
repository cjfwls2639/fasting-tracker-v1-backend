package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.controller.GoogleLinkController;
import com.github.cjfwls2639.fastingtracker.controller.GoogleLinkController.LinkRequest;
import com.github.cjfwls2639.fastingtracker.dto.LoginRequest;
import com.github.cjfwls2639.fastingtracker.dto.LoginResponse;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import com.github.cjfwls2639.fastingtracker.service.AuthTokenService;
import com.github.cjfwls2639.fastingtracker.service.GoogleLinkService;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import com.github.cjfwls2639.fastingtracker.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.util.AopTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// 기존 RecordOwnershipTest의 독립 H2 설정을 재사용한다.
// Google 검증과 토큰 발급만 테스트 대역으로 교체한다.
@SpringJUnitConfig({RecordOwnershipTest.Config.class, GoogleLinkTest.Config.class})
class GoogleLinkTest {
    @TestConfiguration(proxyBeanMethods = false)
    @Import({GoogleLinkService.class, UserService.class})
    static class Config {
        @Bean PasswordEncoder passwords() { return new BCryptPasswordEncoder(4); }
        @Bean AuthTokenService tokens() { return mock(AuthTokenService.class); }
    }

    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired AuthTokenService tokenBean;
    private AuthTokenService tokens;
    @Autowired GoogleLinkService links;
    @Autowired UserService logins;

    private final GoogleTokenVerifier verifier = mock(GoogleTokenVerifier.class);
    private final String email = UUID.randomUUID() + "@example.com";
    private final String subject = UUID.randomUUID().toString();
    private final String password = UUID.randomUUID().toString();
    private GoogleLinkController controller;
    private Long userId;

    @BeforeEach
    void prepare() {
        tokens = AopTestUtils.getUltimateTargetObject(tokenBean);
        reset(tokens);
        controller = new GoogleLinkController(verifier, links);
        userId = users.save(new User(email, passwords.encode(password), "기존 닉네임")).getId();
        when(verifier.verify("verified")).thenReturn(
                new GoogleTokenVerifier.Account(subject, email, "Google 이름"));
    }

    private LoginResponse link() {
        return controller.link(new LinkRequest("verified", password, true));
    }

    private void expectFailure(int status, LinkRequest request) {
        var error = assertThrows(ResponseStatusException.class, () -> controller.link(request));
        assertEquals(status, error.getStatusCode().value());
        verifyNoInteractions(tokens);
    }

    @Test
    void bothLoginMethodsKeepOriginalUserIdAndNickname() {
        long count = users.count();
        var expected = new LoginResponse("test-access", "test-refresh");
        when(tokens.issue(any(User.class))).thenReturn(expected);
        assertSame(expected, link());
        verify(tokens).issue(argThat(user -> userId.equals(user.getId())));
        assertEquals(count, users.count());
        assertEquals(userId, logins.login(new LoginRequest(email, password)).getId());
        var linked = logins.loginWithGoogle(subject, email, "다른 닉네임");
        assertEquals(userId, linked.getId());
        assertEquals("기존 닉네임", linked.getNickname());
        assertEquals(count, users.count());
    }

    @Test
    void consentIsRequired() {
        expectFailure(400, new LinkRequest("verified", password, false));
        verifyNoInteractions(verifier);
        assertTrue(users.findByGoogleSubject(subject).isEmpty());
    }

    @Test
    void rejectedGoogleTokenNeverLinks() {
        when(verifier.verify("invalid")).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        expectFailure(401, new LinkRequest("invalid", password, true));
        assertTrue(users.findByGoogleSubject(subject).isEmpty());
    }

    @Test
    void wrongPasswordNeverLinks() {
        expectFailure(401, new LinkRequest("verified", "wrong-password", true));
        assertTrue(users.findByGoogleSubject(subject).isEmpty());
    }

    @Test
    void unknownEmailDoesNotCreateUser() {
        long count = users.count();
        when(verifier.verify("other")).thenReturn(
                new GoogleTokenVerifier.Account(subject, "missing-" + email, "다른 사람"));
        expectFailure(401, new LinkRequest("other", password, true));
        assertEquals(count, users.count());
        assertTrue(users.findByGoogleSubject(subject).isEmpty());
    }

    @Test
    void existingLinkCannotBeReplaced() {
        when(tokens.issue(any(User.class))).thenReturn(new LoginResponse("a", "b"));
        link();
        reset(tokens);
        String replacement = UUID.randomUUID().toString();
        when(verifier.verify("replace")).thenReturn(
                new GoogleTokenVerifier.Account(replacement, email, "다른 Google"));
        expectFailure(409, new LinkRequest("replace", password, true));
        assertTrue(users.findByGoogleSubject(replacement).isEmpty());
        assertEquals(userId, users.findByGoogleSubject(subject).orElseThrow().getId());
    }

    @Test
    void subjectOwnedByAnotherUserCannotMove() {
        var original = users.save(User.fromGoogle("owner-" + email, "원래 소유자", subject));
        expectFailure(409, new LinkRequest("verified", password, true));
        assertEquals(original.getId(), users.findByGoogleSubject(subject).orElseThrow().getId());
    }

    @Test
    void googleOnlyUserCannotLinkWithAPassword() {
        String otherEmail = "google-" + email;
        users.save(User.fromGoogle(otherEmail, "Google", UUID.randomUUID().toString()));
        when(verifier.verify("google-only")).thenReturn(
                new GoogleTokenVerifier.Account(subject, otherEmail, "다른 Google"));
        expectFailure(401, new LinkRequest("google-only", password, true));
        assertTrue(users.findByGoogleSubject(subject).isEmpty());
    }

    @Test
    void tokenFailureRollsBackLink() {
        when(tokens.issue(any(User.class))).thenThrow(new IllegalStateException("test failure"));
        assertThrows(IllegalStateException.class, this::link);
        verify(tokens).issue(any(User.class));
        assertTrue(users.findByGoogleSubject(subject).isEmpty());
    }
}
