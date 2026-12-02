package com.xdu.activity.dto;

import com.xdu.activity.entity.ActivityType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ActivityUpdateRequest(
        @NotNull(message = "并发编辑版本号 version 不能为空")
        @Min(value = 0, message = "version 不能为负数")
        Integer version,

        @NotBlank(message = "活动名称不能为空")
        @Size(min = 2, max = 100, message = "活动名称长度须为 2 至 100 个字符")
        String name,

        @NotNull(message = "活动类型不能为空")
        ActivityType type,

        @NotBlank(message = "活动简介不能为空")
        @Size(max = 20000, message = "活动简介长度不能超过 20000 字")
        String intro,

        @NotNull(message = "活动开始时间不能为空")
        LocalDateTime startTime,

        @NotNull(message = "活动结束时间不能为空")
        LocalDateTime endTime,

        @NotBlank(message = "活动地点不能为空")
        @Size(max = 200, message = "活动地点长度不能超过 200 个字符")
        String location,

        @NotNull(message = "报名开始时间不能为空")
        LocalDateTime registrationStart,

        @NotNull(message = "报名截止时间不能为空")
        LocalDateTime registrationDeadline,

        @NotNull(message = "人数上限不能为空")
        @Min(value = 1, message = "人数上限必须为正整数")
        Integer capacity,

        @Size(max = 1000, message = "直播链接长度不能超过 1000 个字符")
        String liveUrl
) {
}