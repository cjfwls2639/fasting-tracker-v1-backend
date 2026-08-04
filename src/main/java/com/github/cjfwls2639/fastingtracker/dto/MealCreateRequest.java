package com.github.cjfwls2639.fastingtracker.dto;

import com.github.cjfwls2639.fastingtracker.entity.MealType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record MealCreateRequest (
        @NotNull(message = "식사 종류는 필수입니다.")
        MealType mealType,

        @NotNull(message = "식사 종료 시간은 필수입니다.")
        LocalDateTime endedAt,

        @Size(max = 100, message = "메뉴는 100자 이하여야 합니다.")
        String menu,

        @Size(max = 200, message = "메모는 200자 이하여야 합니다.")
        String memo
) {
}
