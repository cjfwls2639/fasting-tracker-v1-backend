package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.MealCreateRequest;
import com.github.cjfwls2639.fastingtracker.dto.MealResponse;
import com.github.cjfwls2639.fastingtracker.dto.MealUpdateRequest;
import com.github.cjfwls2639.fastingtracker.entity.Meal;
import com.github.cjfwls2639.fastingtracker.exception.MealNotFoundException;
import com.github.cjfwls2639.fastingtracker.repository.MealRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class MealService {
    private final MealRepository mealRepository;

    public MealService(MealRepository mealRepository){
        this.mealRepository = mealRepository;
    }

    public void createMeal(MealCreateRequest request) {
        Meal meal = new Meal(
                request.mealType(),
                request.endedAt(),
                request.menu(),
                request.memo()
        );

        mealRepository.save(meal);
    }

    public List<MealResponse> getMeals(){
        List<Meal> meals = mealRepository.findAll();
        List<MealResponse> responses = new ArrayList<>();
        for(Meal meal : meals){
            responses.add(toResponse(meal));
        }

        return responses;
    }

    public MealResponse getMeal(Long id) {
        Meal meal = mealRepository.findById(id)
                .orElseThrow(() -> new MealNotFoundException(id));

        return toResponse(meal);
    }

    private MealResponse toResponse(Meal meal) {
        return new MealResponse(
                meal.getId(),
                meal.getMealType(),
                meal.getEndedAt(),
                meal.getMenu(),
                meal.getMemo()
        );
    }

    @Transactional
    public MealResponse updateMeal(Long id, MealUpdateRequest request) {
        Meal meal = mealRepository.findById(id)
                .orElseThrow(() -> new MealNotFoundException(id));

        meal.update(
                request.mealType(),
                request.endedAt(),
                request.menu(),
                request.memo()
        );

        return toResponse(meal);
    }
}
