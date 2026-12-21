package com.github.cjfwls2639.fastingtracker.dto;

import com.github.cjfwls2639.fastingtracker.entity.User;

public record CurrentUserResponse(
        String email,
        String nickname,
        boolean hasPassword,
        boolean googleLinked
) {
    public static CurrentUserResponse from(User user) {
        return new CurrentUserResponse(
                user.getEmail(), user.getNickname(), user.hasPassword(), user.hasGoogleLink()
        );
    }
}
