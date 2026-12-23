package com.github.cjfwls2639.fastingtracker;

import com.github.cjfwls2639.fastingtracker.dto.FastingEndRequest;
import com.github.cjfwls2639.fastingtracker.dto.FastingStartRequest;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import com.github.cjfwls2639.fastingtracker.service.FastingSessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(RecordOwnershipTest.Config.class)
class FastingBoundaryTest {
    @Autowired UserRepository users;
    @Autowired FastingSessionService fasts;
    private final LocalDate day = LocalDate.of(2025, 1, 31);

    private Long account() {
        return users.save(new User(UUID.randomUUID() + "@example.com", "unused", "test")).getId();
    }

    @Test
    void eachMidnightBelongsToExactlyOneDay() {
        Long user = account();
        LocalDate next = day.plusDays(1);
        fasts.startFasting(user, new FastingStartRequest(day.atStartOfDay()));
        var first = fasts.endFasting(user, new FastingEndRequest(day.atTime(15, 0)));
        var second = fasts.startFasting(user, new FastingStartRequest(next.atStartOfDay()));
        assertEquals(List.of(first), fasts.getFastingSessions(user, day, day));
        assertEquals(List.of(second), fasts.getFastingSessions(user, next, next));
        assertThrows(IllegalArgumentException.class, () -> fasts.getFastingSessions(user, next, day));
    }

    @Test
    void rejectsOverlappingStartsButAllowsAnExactBoundary() {
        Long user = account();
        var end = day.atTime(15, 0);
        fasts.startFasting(user, new FastingStartRequest(day.atStartOfDay()));
        fasts.endFasting(user, new FastingEndRequest(end));
        assertThrows(IllegalStateException.class, () ->
                fasts.startFasting(user, new FastingStartRequest(end.minusSeconds(1))));
        var second = fasts.startFasting(user, new FastingStartRequest(end));
        assertEquals(second, fasts.getCurrentFasting(user));
    }

    @Test
    void rejectsFutureTimesWithoutChangingCurrentFast() {
        Long user = account();
        var tomorrow = LocalDateTime.now().plusDays(2);
        assertThrows(IllegalArgumentException.class, () ->
                fasts.startFasting(user, new FastingStartRequest(tomorrow)));
        var active = fasts.startFasting(user, new FastingStartRequest(day.atStartOfDay()));
        assertThrows(IllegalArgumentException.class, () ->
                fasts.endFasting(user, new FastingEndRequest(tomorrow)));
        assertEquals(active, fasts.getCurrentFasting(user));
    }

    @Test
    void concurrentStartsLeaveOnlyOneActiveFast() throws Exception {
        Long user = account();
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> start = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            try {
                fasts.startFasting(user, new FastingStartRequest(day.atTime(19, 0)));
                return true;
            } catch (IllegalStateException conflict) {
                assertEquals("이미 진행 중인 단식이 있습니다.", conflict.getMessage());
                return false;
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var one = pool.submit(start);
            var two = pool.submit(start);
            assertNotEquals(one.get(10, TimeUnit.SECONDS), two.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, fasts.getFastingSessions(user).size());
    }
}
