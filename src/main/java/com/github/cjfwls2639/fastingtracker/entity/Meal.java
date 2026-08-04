package com.github.cjfwls2639.fastingtracker.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

@Entity
public class Meal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String mealType;

    private LocalDateTime endedAt;

    private String menu;

    private String memo;

    protected Meal(){
    }

    public Meal(String mealType, LocalDateTime endedAt, String menu, String memo){
        this.mealType = mealType;
        this.endedAt = endedAt;
        this.menu = menu;
        this.memo = memo;
    }

    public void update(String mealType, LocalDateTime endedAt, String menu, String memo) {
        this.mealType = mealType;
        this.endedAt = endedAt;
        this.menu = menu;
        this.memo = memo;
    }

    public Long getId(){
        return id;
    }

    public String getMealType(){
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
