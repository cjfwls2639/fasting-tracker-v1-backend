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

    private LocalDateTime time;

    protected Meal(){
    }

    public Meal(String mealType, LocalDateTime time){
        this.mealType = mealType;
        this.time = time;
    }

    public void update(String mealType, LocalDateTime time) {
        this.mealType = mealType;
        this.time = time;
    }

    public Long getId(){
        return id;
    }

    public String getMealType(){
        return mealType;
    }

    public LocalDateTime getTime(){
        return time;
    }
}
