package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.dto.LoginRequest;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import com.github.cjfwls2639.fastingtracker.service.UserService;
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

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InitialPasswordTest {
    private static final String URL = "/users/me/password";
    private static final String PASSWORD = "Test-only-248!";
    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwt;
    @Autowired UserRepository users;
    @Autowired UserService logins;
    @Autowired PasswordEncoder encoder;
    @MockitoBean GoogleTokenVerifier google;

    private final String email = UUID.randomUUID() + "@example.com";
    private final String sub = UUID.randomUUID().toString();

    private User register() {
        return users.save(User.fromGoogle(email, "original", sub));
    }

    private String challenge(User user) throws Exception {
        String json = mvc.perform(post(URL + "/challenge")
                        .header("Authorization", "Bearer " + jwt.createToken(user.getId())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nonce").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(json, "$.nonce");
    }

    private ResultActions submit(User user, String password) throws Exception {
        return mvc.perform(post(URL).header("Authorization", "Bearer " + jwt.createToken(user.getId()))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"password":"%s","idToken":"proof"}
                        """.formatted(password)));
    }

    @Test
    void addsLoginToSameUserAndNeverOverwritesIt() throws Exception {
        User user = register();
        String nonce = challenge(user);
        when(google.verifyForPassword("proof", nonce))
                .thenReturn(new GoogleTokenVerifier.Account(sub, email, "different"));
        submit(user, PASSWORD).andExpect(status().isNoContent());
        var saved = users.findById(user.getId()).orElseThrow();
        assertNotEquals(PASSWORD, saved.getPassword());
        assertTrue(encoder.matches(PASSWORD, saved.getPassword()));
        assertEquals("original", saved.getNickname());
        assertEquals(user.getId(), logins.login(new LoginRequest(email, PASSWORD)).getId());
        assertEquals(user.getId(), logins.loginWithGoogle(sub, email, "other").getId());
        submit(user, "changed-123").andExpect(status().isForbidden());
        mvc.perform(post(URL + "/challenge").header("Authorization", "Bearer " + jwt.createToken(user.getId())))
                .andExpect(status().isConflict());
        assertEquals(saved.getPassword(), users.findById(user.getId()).orElseThrow().getPassword());
    }

    @Test
    void matchingEmailCannotReplaceGoogleSubjectAndProofCannotBeReused() throws Exception {
        User user = register();
        String nonce = challenge(user);
        when(google.verifyForPassword("proof", nonce))
                .thenReturn(new GoogleTokenVerifier.Account("another-sub", email, "same"));
        submit(user, PASSWORD).andExpect(status().isForbidden())
                .andExpect(header().string("X-Google-Check", "ACCOUNT_MISMATCH"));
        submit(user, PASSWORD).andExpect(status().isForbidden());
        verify(google, times(1)).verifyForPassword("proof", nonce);
        assertNull(users.findById(user.getId()).orElseThrow().getPassword());
    }

    @Test
    void requiresJwtAndRejectsInvalidGoogleProofWithoutRefreshingAppLogin() throws Exception {
        mvc.perform(post(URL + "/challenge")).andExpect(status().isUnauthorized());
        mvc.perform(post(URL)).andExpect(status().isUnauthorized());
        User user = register();
        String nonce = challenge(user);
        when(google.verifyForPassword("proof", nonce))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        submit(user, PASSWORD).andExpect(status().isForbidden())
                .andExpect(header().string("X-Google-Check", "TOKEN_INVALID"));
        assertNull(users.findById(user.getId()).orElseThrow().getPassword());
    }

    @Test
    void rejectsInvalidPasswordsAndPasswordOnlyAccounts() throws Exception {
        User user = register();
        submit(user, "short").andExpect(status().isBadRequest());
        submit(user, "한".repeat(25)).andExpect(status().isBadRequest());
        submit(user, "a".repeat(65)).andExpect(status().isBadRequest());
        assertNull(users.findById(user.getId()).orElseThrow().getPassword());
        User local = users.save(new User(UUID.randomUUID() + "@example.com", "existing", "local"));
        mvc.perform(post(URL + "/challenge").header("Authorization", "Bearer " + jwt.createToken(local.getId())))
                .andExpect(status().isConflict());
        assertFalse(local.setInitialPassword(sub, "replacement"));
        assertTrue(local.linkGoogleIfAbsent(sub));
        assertFalse(local.setInitialPassword(sub, "replacement"));
        assertEquals("existing", local.getPassword());
    }
}
