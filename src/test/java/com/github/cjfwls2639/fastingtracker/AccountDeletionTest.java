package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.entity.*;
import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.repository.*;
import com.github.cjfwls2639.fastingtracker.service.AuthTokenService;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountDeletionTest {
    private static final String URL = "/users/me/delete";
    private static final String PASSWORD = "Test-only-248!";
    private static final String BODY = """
            {"confirmed":true,"password":"Test-only-248!"}
            """;

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired MealRepository meals;
    @Autowired FastingSessionRepository fasts;
    @Autowired RefreshSessionRepository sessions;
    @Autowired RefreshTokenRepository tokens;
    @Autowired PasswordEncoder passwords;
    @Autowired AuthTokenService auth;
    @Autowired JwtProvider jwt;
    @MockitoBean GoogleTokenVerifier google;

    private User register() {
        return users.save(new User(UUID.randomUUID() + "@example.com", passwords.encode(PASSWORD), "test"));
    }

    private ResultActions request(User user, String body) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + jwt.createToken(user.getId())).content(body));
    }

    private void record(User user) {
        LocalDateTime start = LocalDateTime.now().minusHours(4);
        meals.save(new Meal(MealType.LUNCH, start, "사과", null, user));
        FastingSession finished = new FastingSession(start, user);
        finished.end(start.plusHours(1));
        fasts.save(finished);
        fasts.save(new FastingSession(start.plusHours(2), user));
    }

    @Test
    void refusesMissingJwtConfirmationAndAmbiguousCredentials() throws Exception {
        User user = register();
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        request(user, BODY.replace("true", "false")).andExpect(status().isBadRequest());
        request(user, "{\"confirmed\":true}").andExpect(status().isBadRequest());
        request(user, """
                {"confirmed":true,"password":"Test-only-248!","idToken":"extra"}
                """).andExpect(status().isBadRequest());
        assertTrue(users.existsById(user.getId()));
    }

    @Test
    void wrongPasswordKeepsAccountRecordsAndSession() throws Exception {
        User user = register();
        record(user);
        var login = auth.issue(user);
        request(user, BODY.replace(PASSWORD, "wrong-pass")).andExpect(status().isForbidden());
        assertTrue(users.existsById(user.getId()));
        assertEquals(1, meals.findAllByUserId(user.getId()).size());
        assertEquals(2, fasts.findAllByUserId(user.getId()).size());
        assertTrue(auth.refresh(login.refreshToken()).isPresent());
    }

    @Test
    void removesOnlyCurrentUserAndInvalidatesAllDevices() throws Exception {
        User a = register();
        User b = register();
        record(a);
        record(b);
        var other = auth.issue(b);
        long previousSessions = sessions.count();
        long previousTokens = tokens.count();
        var first = auth.issue(a);
        var second = auth.issue(a);
        var rotated = auth.refresh(first.refreshToken()).orElseThrow();
        String oldAccess = jwt.createToken(a.getId());

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + oldAccess).content(BODY))
                .andExpect(status().isNoContent());

        assertFalse(users.existsById(a.getId()));
        assertTrue(meals.findAllByUserId(a.getId()).isEmpty());
        assertTrue(fasts.findAllByUserId(a.getId()).isEmpty());
        assertEquals(previousSessions, sessions.count());
        assertEquals(previousTokens, tokens.count());
        assertTrue(auth.refresh(rotated.refreshToken()).isEmpty());
        assertTrue(auth.refresh(second.refreshToken()).isEmpty());
        mvc.perform(get("/meals").header("Authorization", "Bearer " + oldAccess))
                .andExpect(status().isUnauthorized());
        assertTrue(users.existsById(b.getId()));
        assertEquals(1, meals.findAllByUserId(b.getId()).size());
        assertEquals(2, fasts.findAllByUserId(b.getId()).size());
        assertTrue(auth.refresh(other.refreshToken()).isPresent());
    }

    @Test
    void googleOnlyRequiresVerifiedMatchingSubjectEvenWithSameEmail() throws Exception {
        String sub = UUID.randomUUID().toString();
        User user = users.save(User.fromGoogle(sub + "@example.com", "test", sub));
        request(user, BODY).andExpect(status().isForbidden());
        String body = "{\"confirmed\":true,\"idToken\":\"sample\"}";
        when(google.verifyForDeletion("sample"))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .thenReturn(new GoogleTokenVerifier.Account("other", user.getEmail(), "test"))
                .thenReturn(new GoogleTokenVerifier.Account(sub, user.getEmail(), "test"));
        request(user, body).andExpect(status().isForbidden())
                .andExpect(header().string("X-Google-Check", "TOKEN_INVALID"));
        request(user, body).andExpect(status().isForbidden())
                .andExpect(header().string("X-Google-Check", "ACCOUNT_MISMATCH"));
        assertTrue(users.existsById(user.getId()));
        request(user, body).andExpect(status().isNoContent());
        assertFalse(users.existsById(user.getId()));
    }

    @Test
    void linkedAccountsCanUseEitherMethod() throws Exception {
        User first = register();
        User second = register();
        first.linkGoogleIfAbsent(UUID.randomUUID().toString());
        String sub = UUID.randomUUID().toString();
        second.linkGoogleIfAbsent(sub);
        users.save(first);
        users.save(second);
        when(google.verifyForDeletion("linked")).thenReturn(
                new GoogleTokenVerifier.Account(sub, second.getEmail(), "test"));
        request(first, BODY).andExpect(status().isNoContent());
        request(second, "{\"confirmed\":true,\"idToken\":\"linked\"}").andExpect(status().isNoContent());
        assertFalse(users.existsById(first.getId()));
        assertFalse(users.existsById(second.getId()));
    }

    @Test
    void googleCheckCannotDeleteAndDoesNotAuthorizeAnotherProof() throws Exception {
        String path = "/users/me/verify-google";
        String sub = UUID.randomUUID().toString();
        User a = users.save(User.fromGoogle(sub + "@example.com", "test", sub));
        record(a);
        String nonce = UUID.randomUUID().toString();
        String body = """
                {"idToken":"proof","nonce":"%s"}
                """.formatted(nonce);
        var verified = new GoogleTokenVerifier.Account(sub, a.getEmail(), "test");
        var wrong = new GoogleTokenVerifier.Account("other", a.getEmail(), "test");
        when(google.verifyForDeletion("proof", nonce)).thenReturn(wrong, verified);
        String bearer = "Bearer " + jwt.createToken(a.getId());
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(path).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(header().string("X-Google-Check", "ACCOUNT_MISMATCH"));
        mvc.perform(post(path).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNoContent());
        when(google.verifyForDeletion("swapped")).thenReturn(wrong);
        request(a, """
                {"confirmed":true,"idToken":"swapped"}
                """).andExpect(status().isForbidden());
        assertTrue(users.existsById(a.getId()));
        assertEquals(1, meals.findAllByUserId(a.getId()).size());
        assertEquals(2, fasts.findAllByUserId(a.getId()).size());
    }
}
