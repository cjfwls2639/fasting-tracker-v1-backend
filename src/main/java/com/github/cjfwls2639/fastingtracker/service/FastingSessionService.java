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

    // 첫 단식은 잠글 기록이 없으므로 사용자 행을 잠근다.
    // 모든 단식 변경은 같은 순서로 잠가 검사와 저장 사이에 다른 변경이 끼지 않게 한다.
    private User lockUser(Long userId) {
        return userRepository.findForAccountUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @Transactional
    public FastingSessionResponse startFasting(
            Long userId,
            FastingStartRequest request
    ) {
        User user = lockUser(userId);
        RecordTime.rejectFuture(request.startTime());

        if (fastingSessionRepository.existsByUserIdAndEndTimeIsNull(userId)) {
            throw new IllegalStateException(
                    "이미 진행 중인 단식이 있습니다."
            );
        }

        // 새 단식은 종료 시각이 없다. 직전 단식의 종료와 같으면 이어서 시작할 수 있다.
        if (fastingSessionRepository.existsByUserIdAndEndTimeAfter(userId, request.startTime())) {
            throw new IllegalStateException("이전 단식이 끝나기 전에는 새 단식을 시작할 수 없습니다.");
        }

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
        lockUser(userId);
        RecordTime.rejectFuture(request.endTime());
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
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("조회 시작일은 종료일보다 늦을 수 없습니다.");
        }
        LocalDateTime startTime = startDate.atStartOfDay();

        LocalDateTime endExclusive = endDate
                .plusDays(1)
                .atStartOfDay();

        List<FastingSession> sessions =
                fastingSessionRepository
                        .findStartedInRange(userId, startTime, endExclusive);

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
        lockUser(userId);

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
        lockUser(userId);
        FastingSession session = fastingSessionRepository
                .findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "단식 기록을 찾을 수 없습니다."
                ));

        if (session.getEndTime() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "진행 중인 단식은 수정할 수 없습니다."
            );
        }

        LocalDateTime startTime = request.startTime();
        LocalDateTime endTime = request.endTime();

        if (!endTime.isAfter(startTime)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "종료 시간은 시작 시간보다 이후여야 합니다."
            );
        }

        RecordTime.rejectFuture(endTime);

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

        session.update(startTime, endTime);

        return toResponse(session);
    }
}