package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import com.github.cjfwls2639.fastingtracker.service.AuthTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class RefreshSessionTest {
    @Autowired AuthTokenService auth;
    @Autowired UserRepository users;

    private User createUser() {
        return users.save(new User(UUID.randomUUID() + "@example.com", "unused", "test"));
    }

    @Test
    void replayRevokesOnlyTheSessionThatIssuedTheToken() {
        User user = createUser();
        String first = auth.issue(user).refreshToken();
        String otherDevice = auth.issue(user).refreshToken();
        String next = auth.refresh(first).orElseThrow().refreshToken();

        assertNotEquals(first, next);
        assertTrue(auth.refresh(first).isEmpty());
        assertTrue(auth.refresh(next).isEmpty());
        assertTrue(auth.refresh(otherDevice).isPresent());
    }

    @Test
    void repeatingLogoutDoesNotRestoreRefreshAccess() {
        String token = auth.issue(createUser()).refreshToken();
        auth.logout(token);
        auth.logout(token);
        assertTrue(auth.refresh(token).isEmpty());
    }
}
