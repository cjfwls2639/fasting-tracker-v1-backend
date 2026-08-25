package com.github.cjfwls2639.fastingtracker.dto;

import java.time.LocalDateTime;

public record FastingSessionResponse(
        Long id,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long durationMinutes
) {
}