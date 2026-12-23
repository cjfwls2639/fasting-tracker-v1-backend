package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.MealCreateRequest;
import com.github.cjfwls2639.fastingtracker.dto.MealResponse;
import com.github.cjfwls2639.fastingtracker.dto.MealUpdateRequest;
import com.github.cjfwls2639.fastingtracker.entity.Meal;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.exception.MealNotFoundException;
import com.github.cjfwls2639.fastingtracker.repository.MealRepository;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class MealService {

    private final MealRepository mealRepository;
    private final UserRepository userRepository;

    public MealService(
            MealRepository mealRepository,
            UserRepository userRepository
    ) {
        this.mealRepository = mealRepository;
        this.userRepository = userRepository;
    }

    public MealResponse createMeal(
            Long userId,
            MealCreateRequest request
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow();

        RecordTime.rejectFuture(request.endedAt());
        Meal meal = new Meal(
                request.mealType(),
                request.endedAt(),
                request.menu(),
                request.memo(),
                user
        );

        Meal savedMeal = mealRepository.save(meal);

        return toResponse(savedMeal);
    }

    public List<MealResponse> getMeals(Long userId) {
        List<Meal> meals = mealRepository.findAllByUserId(userId);
        List<MealResponse> responses = new ArrayList<>();

        for (Meal meal : meals) {
            responses.add(toResponse(meal));
        }

        return responses;
    }

    public MealResponse getMeal(Long id, Long userId) {
        Meal meal = mealRepository.findByIdAndUserId(id, userId)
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
    public MealResponse updateMeal(
            Long id,
            Long userId,
            MealUpdateRequest request
    ) {
        Meal meal = mealRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new MealNotFoundException(id));

        RecordTime.rejectFuture(request.endedAt());
        meal.update(
                request.mealType(),
                request.endedAt(),
                request.menu(),
                request.memo()
        );

        return toResponse(meal);
    }

    @Transactional
    public void deleteMeal(Long id, Long userId){
        Meal meal = mealRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new MealNotFoundException(id));

        mealRepository.delete(meal);
    }
}