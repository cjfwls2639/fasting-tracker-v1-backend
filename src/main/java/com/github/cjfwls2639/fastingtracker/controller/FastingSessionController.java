package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.FastingEndRequest;
import com.github.cjfwls2639.fastingtracker.dto.FastingSessionResponse;
import com.github.cjfwls2639.fastingtracker.dto.FastingStartRequest;
import com.github.cjfwls2639.fastingtracker.service.FastingSessionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;
import com.github.cjfwls2639.fastingtracker.dto.FastingUpdateRequest;

@SecurityRequirement(name = "bearerAuth")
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
            Authentication authentication,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        Long userId = (Long) authentication.getPrincipal();

        if (startDate == null && endDate == null) {
            return fastingSessionService.getFastingSessions(userId);
        }

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "startDate와 endDate는 함께 입력해야 합니다."
            );
        }

        return fastingSessionService.getFastingSessions(
                userId,
                startDate,
                endDate
        );
    }

    @GetMapping("/current")
    public FastingSessionResponse getCurrentFasting(
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();

        return fastingSessionService.getCurrentFasting(userId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFastingSession(
            @PathVariable("id") Long id,
            Authentication authentication
    ) {
        Long userId = (Long) authentication.getPrincipal();

        fastingSessionService.deleteFastingSession(userId, id);

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public FastingSessionResponse updateFastingSession(
            @PathVariable("id") Long id,
            Authentication authentication,
            @Valid @RequestBody FastingUpdateRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();

        return fastingSessionService.updateFastingSession(
                userId,
                id,
                request
        );
    }

}