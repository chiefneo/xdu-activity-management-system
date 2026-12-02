package com.xdu.activity.dto;

import com.xdu.activity.entity.Registration;

import java.time.LocalDateTime;

public record AdminRegistrationResponse(
        Long id,
        String name,
        String phoneDisplay,
        String collegeName,
        LocalDateTime registeredAt,
        boolean checkedIn,
        LocalDateTime checkedAt,
        String checkinMethod
) {
    public static AdminRegistrationResponse from(Registration r, boolean revealFullPhone) {
        return new AdminRegistrationResponse(
                r.getId(),
                r.getName(),
                revealFullPhone ? r.getPhone() : r.maskedPhone(),
                r.getCollegeName(),
                r.getRegisteredAt(),
                r.getCheckedAt() != null,
                r.getCheckedAt(),
                r.getCheckinMethod()
        );
    }
}