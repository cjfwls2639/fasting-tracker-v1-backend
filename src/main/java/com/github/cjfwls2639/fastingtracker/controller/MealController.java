package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.MealCreateRequest;
import com.github.cjfwls2639.fastingtracker.dto.MealResponse;
import com.github.cjfwls2639.fastingtracker.dto.MealUpdateRequest;
import com.github.cjfwls2639.fastingtracker.dto.MessageResponse;
import com.github.cjfwls2639.fastingtracker.service.MealService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import java.util.List;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/meals")
public class MealController {

    private final MealService mealService;

    public MealController(MealService mealService) {
        this.mealService = mealService;
    }

    @PostMapping
    public MealResponse createMeal(
            Authentication authentication,
            @Valid @RequestBody MealCreateRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();

        return mealService.createMeal(userId, request);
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
    public MessageResponse deleteMeal(
            @PathVariable Long id,
            Authentication authentication
    ){
        Long userId = (Long) authentication.getPrincipal();

        mealService.deleteMeal(id, userId);

        return new MessageResponse("식사가 삭제되었습니다.");
    }
}