package com.github.cjfwls2639.fastingtracker.repository;

import com.github.cjfwls2639.fastingtracker.entity.Meal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MealRepository extends JpaRepository<Meal, Long>{
    @Modifying
    @Query("delete from Meal r where r.user.id = :userId")
    int deleteRecordsForUser(@Param("userId") Long userId);

    List<Meal> findAllByUserId(Long userId);
    Optional<Meal> findByIdAndUserId(Long id, Long userId);
}
