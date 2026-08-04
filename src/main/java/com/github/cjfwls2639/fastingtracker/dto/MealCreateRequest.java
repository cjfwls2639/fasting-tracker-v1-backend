package com.github.cjfwls2639.fastingtracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record MealCreateRequest (
        @NotBlank(message = "식사 종류는 필수입니다.")
        String mealType,

        @NotNull(message = "식사 종료 시간은 필수입니다.")
        LocalDateTime endedAt,

        @Size(max = 100, message = "메뉴는 100자 이하여야 합니다.")
        String menu,

        @Size(max = 200, message = "메모는 200자 이하여야 합니다.")
        String memo
) {
}
