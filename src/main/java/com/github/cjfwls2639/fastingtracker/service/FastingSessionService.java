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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.github.cjfwls2639.fastingtracker.dto.FastingUpdateRequest;
import java.time.ZoneId;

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
    @Transactional
    public void deleteFastingSession(Long userId, Long id) {

        FastingSession session = fastingSessionRepository
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "단식 기록을 찾을 수 없습니다."
                ));

        if (session.getEndTime() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "진행 중인 단식은 삭제할 수 없습니다."
            );
        }

        fastingSessionRepository.delete(session);
    }

    public FastingSessionResponse getCurrentFasting(Long userId) {
        FastingSession session =
                fastingSessionRepository.findByUserIdAndEndTimeIsNull(userId)
                        .orElseThrow(() ->
                                new IllegalStateException("진행 중인 단식이 없습니다.")
                        );

        return toResponse(session);
    }

    @Transactional
    public FastingSessionResponse updateFastingSession(
            Long userId,
            Long id,
            FastingUpdateRequest request
    ) {
        // 1. 본인 소유 기록 조회
        FastingSession session = fastingSessionRepository
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "단식 기록을 찾을 수 없습니다."
                ));

        // 2. 진행 중인 단식 수정 방지
        if (session.getEndTime() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "진행 중인 단식은 수정할 수 없습니다."
            );
        }

        LocalDateTime startTime = request.startTime();
        LocalDateTime endTime = request.endTime();

        // 3. 시작 시간과 종료 시간 순서 검증
        if (!endTime.isAfter(startTime)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "종료 시간은 시작 시간보다 이후여야 합니다."
            );
        }

        // 4. 미래 시간 입력 방지
        LocalDateTime now =
                LocalDateTime.now(ZoneId.of("Asia/Seoul"));

        if (endTime.isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "미래 시간은 입력할 수 없습니다."
            );
        }

        // 5. 다른 단식 기록과 시간 중복 검사
        long overlapCount =
                fastingSessionRepository.countOverlappingSessions(
                        userId,
                        id,
                        startTime,
                        endTime
                );

        if (overlapCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "다른 단식 기록과 시간이 겹칩니다."
            );
        }

        // 6. 단식 기록 수정
        session.update(startTime, endTime);

        return toResponse(session);
    }
}