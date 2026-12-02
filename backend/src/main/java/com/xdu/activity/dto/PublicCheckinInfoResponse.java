package com.xdu.activity.dto;

import com.xdu.activity.entity.CheckinMode;

import java.time.LocalDateTime;

public record PublicCheckinInfoResponse(
        Long activityId,
        String activityName,
        String location,
        CheckinMode mode,
        LocalDateTime openTime,
        LocalDateTime closeTime,
        boolean checkinOpen,
        boolean requiresDynamic,
        boolean requiresGeo,
        Integer radiusM,
        Integer maxAccuracyM
) {
}
