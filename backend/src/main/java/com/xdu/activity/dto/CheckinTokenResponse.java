package com.xdu.activity.dto;

import java.time.LocalDateTime;

public record CheckinTokenResponse(
        Long tokenId,
        String token,
        String checkinUrl,
        String qrImageBase64,
        LocalDateTime issuedAt,
        LocalDateTime expiresAt,
        int refreshSeconds
) {
}
