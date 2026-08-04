package com.github.cjfwls2639.fastingtracker.dto;

import com.github.cjfwls2639.fastingtracker.entity.MealType;

import java.time.LocalDateTime;

public record MealResponse (
        Long id,
        MealType mealType,
        LocalDateTime endedAt,
        String menu,
        String memo
) {
}
