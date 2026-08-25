package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.FastingEndRequest;
import com.github.cjfwls2639.fastingtracker.dto.FastingSessionResponse;
import com.github.cjfwls2639.fastingtracker.dto.FastingStartRequest;
import com.github.cjfwls2639.fastingtracker.entity.FastingSession;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.repository.FastingSessionRepository;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class FastingSessionService {

    private final FastingSessionRepository fastingSessionRepository;
    private final UserRepository userRepository;

    public FastingSessionService(
            FastingSessionRepository fastingSessionRepository,
            UserRepository userRepository
    ) {
        this.fastingSessionRepository = fastingSessionRepository;
        this.userRepository = userRepository;
    }

    public FastingSessionResponse startFasting(
            Long userId,
            FastingStartRequest request
    ) {
        if (fastingSessionRepository.existsByUserIdAndEndTimeIsNull(userId)) {
            throw new IllegalStateException(
                    "이미 진행 중인 단식이 있습니다."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow();

        FastingSession fastingSession =
                new FastingSession(request.startTime(), user);

        FastingSession saved =
                fastingSessionRepository.save(fastingSession);

        return toResponse(saved);
    }

    @Transactional
    public FastingSessionResponse endFasting(
            Long userId,
            FastingEndRequest request
    ) {
        FastingSession session =
                fastingSessionRepository.findByUserIdAndEndTimeIsNull(userId)
                        .orElseThrow(() ->
                                new IllegalStateException("진행 중인 단식이 없습니다.")
                        );

        if (!request.endTime().isAfter(session.getStartTime())) {
            throw new IllegalArgumentException(
                    "단식 종료 시간은 시작 시간보다 이후여야 합니다."
            );
        }

        session.end(request.endTime());

        return toResponse(session);
    }

    public List<FastingSessionResponse> getFastingSessions(Long userId) {
        List<FastingSession> sessions =
                fastingSessionRepository.findAllByUserId(userId);

        List<FastingSessionResponse> responses = new ArrayList<>();

        for (FastingSession session : sessions) {
            responses.add(toResponse(session));
        }

        return responses;
    }

    public List<FastingSessionResponse> getFastingSessions(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        LocalDateTime startTime = startDate.atStartOfDay();

        LocalDateTime endTime = endDate
                .plusDays(1)
                .atStartOfDay();

        List<FastingSession> sessions =
                fastingSessionRepository
                        .findAllByUserIdAndStartTimeBetween(
                                userId,
                                startTime,
                                endTime
                        );

        List<FastingSessionResponse> responses = new ArrayList<>();

        for (FastingSession session : sessions) {
            responses.add(toResponse(session));
        }

        return responses;
    }

    private FastingSessionResponse toResponse(FastingSession session) {
        Long durationMinutes = null;

        if (session.getEndTime() != null) {
            durationMinutes = Duration.between(
                    session.getStartTime(),
                    session.getEndTime()
            ).toMinutes();
        }

        return new FastingSessionResponse(
                session.getId(),
                session.getStartTime(),
                session.getEndTime(),
                durationMinutes
        );
    }

    public FastingSessionResponse getCurrentFasting(Long userId) {
        FastingSession session =
                fastingSessionRepository.findByUserIdAndEndTimeIsNull(userId)
                        .orElseThrow(() ->
                                new IllegalStateException("진행 중인 단식이 없습니다.")
                        );

        return toResponse(session);
    }
}