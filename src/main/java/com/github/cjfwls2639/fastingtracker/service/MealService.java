package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.MealCreateRequest;
import com.github.cjfwls2639.fastingtracker.entity.Meal;
import com.github.cjfwls2639.fastingtracker.repository.MealRepository;
import org.springframework.stereotype.Service;

@Service
public class MealService {
    private final MealRepository mealRepository;

    public MealService(MealRepository mealRepository){
        this.mealRepository = mealRepository;
    }

    public void createMeal(MealCreateRequest request){
        Meal meal = new Meal(
                request.mealType(),
                request.time()
        );

        mealRepository.save(meal);
    }
}
