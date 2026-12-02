package com.xdu.activity.dto;

import com.xdu.activity.entity.CheckinMode;
import com.xdu.activity.entity.CheckinPolicy;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CheckinPolicyResponse(
        Long activityId,
        CheckinMode mode,
        LocalDateTime openTime,
        LocalDateTime closeTime,
        BigDecimal centerLat,
        BigDecimal centerLng,
        Integer radiusM,
        Integer maxAccuracyM,
        Integer refreshSeconds,
        LocalDateTime updatedAt,
        String staticCheckinUrl,
        String staticQrImageUrl
) {
    public static CheckinPolicyResponse from(CheckinPolicy p, String publicBaseUrl) {
        String base = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return new CheckinPolicyResponse(
                p.getActivityId(),
                p.getMode(),
                p.getOpenTime(),
                p.getCloseTime(),
                p.getCenterLat(),
                p.getCenterLng(),
                p.getRadiusM(),
                p.getMaxAccuracyM(),
                p.getRefreshSeconds(),
                p.getUpdatedAt(),
                base + "/checkin/" + p.getActivityId(),
                "/api/admin/activities/" + p.getActivityId() + "/checkin-qrcode"
        );
    }
}
