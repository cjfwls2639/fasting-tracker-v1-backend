package com.github.cjfwls2639.fastingtracker.exception;

public class LoginFailedExecption extends RuntimeException{

    public LoginFailedExecption(){
        super("이메일 또는 비밀번호가 올바르지 않습니다.");
    }
}
