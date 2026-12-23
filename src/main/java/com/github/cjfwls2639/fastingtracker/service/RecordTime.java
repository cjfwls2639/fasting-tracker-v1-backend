package com.github.cjfwls2639.fastingtracker.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

final class RecordTime {
    // V1의 API는 시간대 정보가 없는 한국 현지 시각을 사용한다.
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private RecordTime() {}

    static void rejectFuture(LocalDateTime time) {
        if (time.isAfter(LocalDateTime.now(SEOUL))) {
            throw new IllegalArgumentException("미래 시각은 기록할 수 없습니다.");
        }
    }
}
