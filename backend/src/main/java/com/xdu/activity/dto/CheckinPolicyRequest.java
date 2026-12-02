package com.xdu.activity.dto;

import com.xdu.activity.entity.CheckinMode;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CheckinPolicyRequest(
        @NotNull(message = "请选择签到校验模式")
        CheckinMode mode,

        @NotNull(message = "请设置签到开放时间")
        LocalDateTime openTime,

        @NotNull(message = "请设置签到结束时间")
        LocalDateTime closeTime,

        BigDecimal centerLat,
        BigDecimal centerLng,
        Integer radiusM,
        Integer maxAccuracyM
) {
}
