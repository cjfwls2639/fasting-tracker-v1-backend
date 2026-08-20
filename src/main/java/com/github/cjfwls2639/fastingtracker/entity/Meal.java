package com.github.cjfwls2639.fastingtracker.entity;

import jakarta.persistence.*;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

@Entity
public class Meal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private MealType mealType;

    private LocalDateTime endedAt;

    private String menu;

    private String memo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    protected Meal(){
    }

    public Meal(
            MealType mealType,
            LocalDateTime endedAt,
            String menu,
            String memo,
            User user
    ){
        this.mealType = mealType;
        this.endedAt = endedAt;
        this.menu = menu;
        this.memo = memo;
        this.user = user;
    }

    public void update(MealType mealType, LocalDateTime endedAt, String menu, String memo) {
        this.mealType = mealType;
        this.endedAt = endedAt;
        this.menu = menu;
        this.memo = memo;
    }

    public Long getId(){
        return id;
    }

    public MealType getMealType(){
        return mealType;
    }

    public LocalDateTime getEndedAt(){
        return endedAt;
    }

    public String getMenu(){
        return menu;
    }

    public String getMemo(){
        return memo;
    }
}
