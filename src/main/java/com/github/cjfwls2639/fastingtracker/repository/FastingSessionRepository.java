package com.github.cjfwls2639.fastingtracker.repository;

import com.github.cjfwls2639.fastingtracker.entity.FastingSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FastingSessionRepository
        extends JpaRepository<FastingSession, Long> {

    List<FastingSession> findAllByUserId(Long userId);

    boolean existsByUserIdAndEndTimeIsNull(Long userId);

    Optional<FastingSession> findByUserIdAndEndTimeIsNull(Long userId);

    Optional<FastingSession> findByIdAndUserId(Long id, Long userId);

    List<FastingSession> findAllByUserIdAndStartTimeBetween(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime
    );
}