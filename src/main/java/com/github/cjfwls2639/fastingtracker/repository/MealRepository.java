package com.github.cjfwls2639.fastingtracker.repository;

import com.github.cjfwls2639.fastingtracker.entity.Meal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MealRepository extends JpaRepository<Meal, Long>{
    List<Meal> findAllByUserId(Long userId);
    Optional<Meal> findByIdAndUserId(Long id, Long userId);
}
