package com.xdu.activity.dto;

import java.time.LocalDateTime;

public record PosterPublishRequest(
        LocalDateTime validFrom,
        LocalDateTime validUntil
) {
}