package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.FastingEndRequest;
import com.github.cjfwls2639.fastingtracker.dto.FastingSessionResponse;
import com.github.cjfwls2639.fastingtracker.dto.FastingStartRequest;
import com.github.cjfwls2639.fastingtracker.service.FastingSessionService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/fasting-sessions")
public class FastingSessionController {

    private final FastingSessionService fastingSessionService;

    public FastingSessionController(
            FastingSessionService fastingSessionService
    ) {
        this.fastingSessionService = fastingSessionService;
    }

    @PostMapping
    public FastingSessionResponse startFasting(
            Authentication authentication,
            @Valid @RequestBody FastingStartRequest request
    ) {

        Long userId = (Long) authentication.getPrincipal();

        return fastingSessionService.startFasting(userId, request);
    }

    @PutMapping("/current/end")
    public FastingSessionResponse endFasting(
            Authentication authentication,
            @Valid @RequestBody FastingEndRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();

        return fastingSessionService.endFasting(userId, request);
    }

    @GetMapping
    public List<FastingSessionResponse> getFastingSessions(
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();

        return fastingSessionService.getFastingSessions(userId);
    }

    @GetMapping("/current")
    public FastingSessionResponse getCurrentFasting(
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();

        return fastingSessionService.getCurrentFasting(userId);
    }
}