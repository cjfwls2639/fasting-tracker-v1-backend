package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.entity.Meal;
import com.github.cjfwls2639.fastingtracker.entity.MealType;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.jwt.JwtProvider;
import com.github.cjfwls2639.fastingtracker.repository.MealRepository;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void mealsWithoutJwtReturns401() throws Exception {

        mockMvc.perform(
                        get("/meals")
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }
    @Autowired
    private JwtProvider jwtProvider;

    @Test
    void mealsWithValidJwtReturns200() throws Exception {

        User user = userRepository.save(
                new User("valid-jwt@example.com", "unused", "valid-jwt")
        );
        String token = jwtProvider.createToken(user.getId());

        mockMvc.perform(
                        get("/meals")
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(
                        status().isOk()
                );
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MealRepository mealRepository;

    @Test
    void cannotAccessOtherUsersMeal() throws Exception {

        User user1 = userRepository.save(
                new User(
                        "user1@test.com",
                        "password",
                        "user1"
                )
        );

        User user2 = userRepository.save(
                new User(
                        "user2@test.com",
                        "password",
                        "user2"
                )
        );

        Meal user2Meal = mealRepository.save(
                new Meal(
                        MealType.DINNER,
                        LocalDateTime.of(2026, 8, 26, 19, 0),
                        "김치찌개",
                        "user2 meal",
                        user2
                )
        );

        String user1Token = jwtProvider.createToken(user1.getId());

        mockMvc.perform(
                        get("/meals/" + user2Meal.getId())
                                .header(
                                        "Authorization",
                                        "Bearer " + user1Token
                                )
                )
                .andExpect(
                        status().isNotFound()
                );
    }
}