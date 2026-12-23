package com.github.cjfwls2639.fastingtracker.repository;

import com.github.cjfwls2639.fastingtracker.entity.FastingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FastingSessionRepository
        extends JpaRepository<FastingSession, Long> {

    @Modifying
    @Query("delete from FastingSession r where r.user.id = :userId")
    int deleteRecordsForUser(@Param("userId") Long userId);

    List<FastingSession> findAllByUserId(Long userId);

    boolean existsByUserIdAndEndTimeIsNull(Long userId);

    boolean existsByUserIdAndEndTimeAfter(Long userId, LocalDateTime startTime);

    Optional<FastingSession> findByUserIdAndEndTimeIsNull(Long userId);

    Optional<FastingSession> findByIdAndUserId(Long id, Long userId);

    @Query("""
        select f from FastingSession f
        where f.user.id = :userId
          and f.startTime >= :startInclusive
          and f.startTime < :endExclusive
        """)
    List<FastingSession> findStartedInRange(
            @Param("userId") Long userId,
            @Param("startInclusive") LocalDateTime startInclusive,
            @Param("endExclusive") LocalDateTime endExclusive
    );

    @Query("""
        SELECT COUNT(f)
        FROM FastingSession f
        WHERE f.user.id = :userId
        AND f.id <> :id
        AND f.startTime < :endTime
        AND (f.endTime IS NULL OR f.endTime > :startTime)
        """)
    long countOverlappingSessions(
            @Param("userId") Long userId,
            @Param("id") Long id,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}