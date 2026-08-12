package com.github.cjfwls2639.fastingtracker.controller;


import com.github.cjfwls2639.fastingtracker.dto.UserCreateRequest;
import com.github.cjfwls2639.fastingtracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService){
        this.userService = userService;
    }

    @PostMapping
    public String createUser(
            @Valid @RequestBody UserCreateRequest request
            ){
        userService.createUser(request);
        return "회원가입 완료";
    }


}
