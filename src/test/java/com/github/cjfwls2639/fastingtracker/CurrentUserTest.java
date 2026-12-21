package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CurrentUserTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired JwtProvider jwt;

    @Test
    void needsAuthentication() throws Exception {
        mvc.perform(get("/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void passwordOnly() throws Exception {
        check(new User(email(), "stored-password-hash", "email-user"), true, false);
    }

    @Test
    void googleOnly() throws Exception {
        check(User.fromGoogle(email(), "google-user", UUID.randomUUID().toString()), false, true);
    }

    @Test
    void linkedUserCanUseBoth() throws Exception {
        User linked = new User(email(), "stored-password-hash", "linked-user");
        linked.linkGoogleIfAbsent(UUID.randomUUID().toString());
        check(linked, true, true);
    }

    private String email() {
        return UUID.randomUUID() + "@example.com";
    }

    private void check(User user, boolean password, boolean google) throws Exception {
        User me = users.save(user);
        User other = users.save(new User(email(), "unused", "other"));
        mvc.perform(get("/users/me")
                        .param("userId", other.getId().toString())
                        .header("Authorization", "Bearer " + jwt.createToken(me.getId())))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.*", hasSize(4)))
                .andExpect(jsonPath("$.email").value(me.getEmail()))
                .andExpect(jsonPath("$.nickname").value(me.getNickname()))
                .andExpect(jsonPath("$.hasPassword").value(password))
                .andExpect(jsonPath("$.googleLinked").value(google));
    }
}
