package com.github.cjfwls2639.fastingtracker.dto;

import java.time.LocalDateTime;

public record MealCreateRequest (
        String mealType,
        LocalDateTime endedAt,
        String menu,
        String memo
) {
}
