package com.github.cjfwls2639.fastingtracker.repository;

import com.github.cjfwls2639.fastingtracker.entity.Meal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealRepository
    extends JpaRepository<Meal, Long>{

}
