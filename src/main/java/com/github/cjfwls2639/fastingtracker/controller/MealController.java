package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.MealCreateRequest;
import com.github.cjfwls2639.fastingtracker.dto.MealResponse;
import com.github.cjfwls2639.fastingtracker.dto.MealUpdateRequest;
import com.github.cjfwls2639.fastingtracker.service.MealService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import java.util.List;

@RestController
@RequestMapping("/meals")
public class MealController {

    private final MealService mealService;

    public MealController(MealService mealService) {
        this.mealService = mealService;
    }

    @PostMapping
    public String createMeal(
            Authentication authentication,
            @Valid @RequestBody MealCreateRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();

        mealService.createMeal(userId, request);

        return "저장 완료";
    }

    @GetMapping
    public List<MealResponse> getMeals(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return mealService.getMeals(userId);
    }

    @GetMapping("/{id}")
    public MealResponse getMeal(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return mealService.getMeal(id, userId);
    }

    @PutMapping("/{id}")
    public MealResponse updateMeal(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody MealUpdateRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return mealService.updateMeal(id, userId, request);
    }

    @DeleteMapping("/{id}")
    public String deleteMeal(
            @PathVariable Long id,
            Authentication authentication
    ){
        Long userId = (Long) authentication.getPrincipal();

        mealService.deleteMeal(id, userId);

        return "삭제완료";
    }
}