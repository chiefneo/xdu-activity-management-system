package com.xdu.activity.dto;

import java.math.BigDecimal;

public record CheckinStatsResponse(
        Long activityId,
        String activityName,
        int enrolledCount,
        int checkedInCount,
        BigDecimal checkinRatePercent
) {
}
