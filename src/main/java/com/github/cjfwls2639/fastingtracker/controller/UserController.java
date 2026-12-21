package com.github.cjfwls2639.fastingtracker.controller;


import com.github.cjfwls2639.fastingtracker.dto.CurrentUserResponse;
import com.github.cjfwls2639.fastingtracker.dto.UserCreateRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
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

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<CurrentUserResponse> me(@AuthenticationPrincipal Long userId) {
        // 조회 대상은 JWT 필터에서 확인한 로그인 사용자로 고정한다.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(userService.getCurrentUser(userId));
    }

    @PostMapping
    public String createUser(
            @Valid @RequestBody UserCreateRequest request
            ){
        userService.createUser(request);
        return "회원가입 완료";
    }


}
