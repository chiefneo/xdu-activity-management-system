package com.xdu.activity.dto;

import com.xdu.activity.entity.CheckinMode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CheckinReceiptResponse(
        Long checkinId,
        Long activityId,
        String activityName,
        String name,
        String maskedPhone,
        CheckinMode method,
        BigDecimal distanceM,
        BigDecimal accuracyM,
        LocalDateTime checkedAt
) {
}
