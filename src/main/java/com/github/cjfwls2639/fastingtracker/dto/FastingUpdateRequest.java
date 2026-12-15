package com.github.cjfwls2639.fastingtracker.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record FastingUpdateRequest(

        @NotNull(message = "단식 시작 시간은 필수입니다.")
        LocalDateTime startTime,

        @NotNull(message = "단식 종료 시간은 필수입니다.")
        LocalDateTime endTime

) {
}