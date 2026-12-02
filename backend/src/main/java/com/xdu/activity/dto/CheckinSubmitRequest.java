package com.xdu.activity.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CheckinSubmitRequest(
        @NotBlank(message = "请输入报名时使用的手机号")
        String phone,

        String token,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal accuracyM,
        OffsetDateTime capturedAt
) {
}
