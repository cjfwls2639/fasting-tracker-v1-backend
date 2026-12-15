package com.github.cjfwls2639.fastingtracker.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class FastingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime startTime;

    private LocalDateTime endTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    protected FastingSession() {
    }

    public FastingSession(
            LocalDateTime startTime,
            User user
    ) {
        this.startTime = startTime;
        this.user = user;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void end(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public void update(
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {
        this.startTime = startTime;
        this.endTime = endTime;
    }
}