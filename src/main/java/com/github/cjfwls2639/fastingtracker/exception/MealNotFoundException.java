package com.github.cjfwls2639.fastingtracker.exception;

public class MealNotFoundException extends RuntimeException{
    public MealNotFoundException(Long id){
        super("식사를 찾을 수 없습니다. id=" + id);
    }
}
