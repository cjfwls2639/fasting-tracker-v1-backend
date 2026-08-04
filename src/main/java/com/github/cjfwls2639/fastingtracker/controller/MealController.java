package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.MealCreateRequest;
import com.github.cjfwls2639.fastingtracker.dto.MealResponse;
import com.github.cjfwls2639.fastingtracker.dto.MealUpdateRequest;
import com.github.cjfwls2639.fastingtracker.service.MealService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/meals")
public class MealController {

    private final MealService mealService;

    public MealController(MealService mealService) {
        this.mealService = mealService;
    }

    @PostMapping
    public String createMeal(@Valid @RequestBody MealCreateRequest request) {
        mealService.createMeal(request);
        return "저장 완료";
    }

    @GetMapping
    public List<MealResponse> getMeals() {
        return mealService.getMeals();
    }

    @GetMapping("/{id}")
    public MealResponse getMeal(@PathVariable Long id) {
        return mealService.getMeal(id);
    }

    @PutMapping("/{id}")
    public MealResponse updateMeal(
            @PathVariable Long id,
            @Valid @RequestBody MealUpdateRequest request
    ) {
        return mealService.updateMeal(id, request);
    }
}