package com.github.cjfwls2639.fastingtracker.dto;

import java.time.LocalDateTime;

public record MealUpdateRequest(
        String mealType,
        LocalDateTime endedAt,
        String menu,
        String memo
) {
}