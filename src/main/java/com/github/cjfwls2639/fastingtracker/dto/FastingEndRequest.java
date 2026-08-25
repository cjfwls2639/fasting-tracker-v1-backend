package com.github.cjfwls2639.fastingtracker.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record FastingEndRequest(
        @NotNull(message = "단식 종료 시간은 필수입니다.")
        LocalDateTime endTime
) {
}