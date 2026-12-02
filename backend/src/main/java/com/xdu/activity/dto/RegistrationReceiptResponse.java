package com.xdu.activity.dto;

import java.time.LocalDateTime;

public record RegistrationReceiptResponse(
        Long registrationId,
        Long activityId,
        String activityName,
        String name,
        String maskedPhone,
        String collegeName,
        LocalDateTime registeredAt
) {
}