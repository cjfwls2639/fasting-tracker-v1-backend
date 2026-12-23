package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.dto.*;
import com.github.cjfwls2639.fastingtracker.entity.MealType;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.exception.MealNotFoundException;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import com.github.cjfwls2639.fastingtracker.service.FastingSessionService;
import com.github.cjfwls2639.fastingtracker.service.MealService;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// 실제 서비스와 JPA 저장소를 사용한다. HTTP 요청과 JWT 인증은 이 테스트의 범위에서 제외한다.
@SpringJUnitConfig(RecordOwnershipTest.Config.class)
class RecordOwnershipTest {

    @Autowired
    UserRepository users;
    @Autowired
    MealService meals;
    @Autowired
    FastingSessionService fasts;

    private static final LocalDateTime START = LocalDateTime.of(2025, 1, 10, 20, 0);
    private static final LocalDateTime END = START.plusHours(16);
    private Long a;
    private Long b;

    @BeforeEach
    void createTwoUsers() {
        a = createUser("A");
        b = createUser("B");
    }

    @Test
    void futureMealIsRejectedOnCreateAndUpdate() {
        var future = LocalDateTime.now().plusDays(2);
        assertThrows(IllegalArgumentException.class, () -> meals.createMeal(a,
                new MealCreateRequest(MealType.LUNCH, future, null, null)));
        var original = createMeal(a, "사과");
        assertThrows(IllegalArgumentException.class, () -> meals.updateMeal(original.id(), a,
                new MealUpdateRequest(MealType.LUNCH, future, null, null)));
        assertEquals(List.of(original), meals.getMeals(a));
    }

    @Test
    @DisplayName("각 계정은 자신의 식사만 조회·수정·삭제할 수 있다")
    void ownersCanManageMeals() {
        var first = createMeal(a, "사과");
        var second = createMeal(b, "배");
        assertEquals(List.of(first), meals.getMeals(a));
        assertEquals(List.of(second), meals.getMeals(b));

        for (Long owner : List.of(a, b)) {
            Long id = meals.getMeals(owner).getFirst().id();
            var saved = meals.updateMeal(id, owner, mealChange());
            assertEquals("수정한 메뉴", saved.menu());
            assertEquals(saved, meals.getMeal(id, owner));
            meals.deleteMeal(id, owner);
            assertTrue(meals.getMeals(owner).isEmpty());
        }
    }

    @Test
    @DisplayName("다른 계정의 식사는 조회·수정·삭제할 수 없고 원본이 유지된다")
    void otherUsersCannotChangeMeals() {
        var first = createMeal(a, "사과");
        var second = createMeal(b, "배");
        checkMealBlocked(a, b, first);
        checkMealBlocked(b, a, second);
        assertEquals(List.of(first), meals.getMeals(a));
        assertEquals(List.of(second), meals.getMeals(b));
    }

    private void checkMealBlocked(Long owner, Long other, MealResponse original) {
        Long id = original.id();
        // MealService의 매개변수 순서는 기록 ID, 사용자 ID다.
        assertThrows(MealNotFoundException.class, () -> meals.getMeal(id, other));
        assertThrows(MealNotFoundException.class, () -> meals.updateMeal(id, other, mealChange()));
        assertEquals(original, meals.getMeal(id, owner));
        assertThrows(MealNotFoundException.class, () -> meals.deleteMeal(id, other));
        assertEquals(original, meals.getMeal(id, owner));
    }

    @Test
    @DisplayName("두 계정의 단식 시간이 겹쳐도 각자 자기 기록을 수정·삭제할 수 있다")
    void ownersCanManageFasts() {
        var first = createFast(a);
        var second = createFast(b);
        assertEquals(List.of(first), fasts.getFastingSessions(a));
        assertEquals(List.of(second), fasts.getFastingSessions(b));

        for (Long owner : List.of(a, b)) {
            Long id = fasts.getFastingSessions(owner).getFirst().id();
            var saved = fasts.updateFastingSession(owner, id, fastChange());
            assertEquals(START.plusMinutes(30), saved.startTime());
            assertEquals(END, saved.endTime());
            assertEquals(Long.valueOf(930), saved.durationMinutes());
            assertEquals(List.of(saved), fasts.getFastingSessions(owner));
            fasts.deleteFastingSession(owner, id);
            assertTrue(fasts.getFastingSessions(owner).isEmpty());
        }
    }

    @Test
    @DisplayName("다른 계정의 단식 수정·삭제는 404 예외로 거부되고 원본이 유지된다")
    void otherUsersCannotChangeFasts() {
        var first = createFast(a);
        var second = createFast(b);
        checkFastBlocked(a, b, first);
        checkFastBlocked(b, a, second);
        assertEquals(List.of(first), fasts.getFastingSessions(a));
        assertEquals(List.of(second), fasts.getFastingSessions(b));
    }

    private void checkFastBlocked(Long owner, Long other, FastingSessionResponse original) {
        // FastingSessionService는 사용자 ID, 기록 ID 순서다.
        var updateError = assertThrows(ResponseStatusException.class,
                () -> fasts.updateFastingSession(other, original.id(), fastChange()));
        assertEquals(404, updateError.getStatusCode().value());
        assertEquals(List.of(original), fasts.getFastingSessions(owner));

        var deleteError = assertThrows(ResponseStatusException.class,
                () -> fasts.deleteFastingSession(other, original.id()));
        assertEquals(404, deleteError.getStatusCode().value());
        assertEquals(List.of(original), fasts.getFastingSessions(owner));
    }

    private Long createUser(String name) {
        String email = UUID.randomUUID() + "@example.com";
        return users.save(new User(email, "unused-in-test", name)).getId();
    }

    private MealResponse createMeal(Long owner, String menu) {
        return meals.createMeal(owner, new MealCreateRequest(MealType.LUNCH, END, menu, null));
    }

    private MealUpdateRequest mealChange() {
        return new MealUpdateRequest(MealType.LUNCH, END.plusMinutes(10), "수정한 메뉴", "메모");
    }

    private FastingSessionResponse createFast(Long owner) {
        fasts.startFasting(owner, new FastingStartRequest(START));
        return fasts.endFasting(owner, new FastingEndRequest(END));
    }

    private FastingUpdateRequest fastChange() {
        return new FastingUpdateRequest(START.plusMinutes(30), END);
    }

    // 앱의 DB 설정을 읽지 않고 테스트 전용 H2 메모리 DB를 만든다.
    // 테스트 전체를 한 트랜잭션으로 묶지 않아 각 서비스 호출 후 저장 결과를 다시 읽을 수 있다.
    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = UserRepository.class)
    @Import({MealService.class, FastingSessionService.class})
    static class Config {
        @Bean(destroyMethod = "shutdown")
        EmbeddedDatabase dataSource() {
            return new EmbeddedDatabaseBuilder()
                    .setType(EmbeddedDatabaseType.H2)
                    .generateUniqueName(true)
                    .build();
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(EmbeddedDatabase dataSource) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setPackagesToScan(User.class.getPackageName());
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
    }
}
