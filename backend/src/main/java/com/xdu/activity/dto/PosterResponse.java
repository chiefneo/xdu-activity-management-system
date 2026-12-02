package com.xdu.activity.dto;

import com.xdu.activity.entity.Poster;

import java.time.LocalDateTime;

public record PosterResponse(
        Long posterId,
        Long activityId,
        Integer versionNo,
        String publicCode,
        String shareUrl,
        String qrImageUrl,
        LocalDateTime validFrom,
        LocalDateTime validUntil,
        boolean revoked,
        LocalDateTime generatedAt
) {
    public static PosterResponse from(Poster p, String publicBaseUrl) {
        String base = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        return new PosterResponse(
                p.getId(),
                p.getActivityId(),
                p.getVersionNo(),
                p.getPublicCode(),
                base + "/p/" + p.getPublicCode(),
                "/api/public/posters/" + p.getPublicCode() + "/qrcode",
                p.getValidFrom(),
                p.getValidUntil(),
                p.getIsRevoked() != null && p.getIsRevoked() == 1,
                p.getGeneratedAt()
        );
    }
}