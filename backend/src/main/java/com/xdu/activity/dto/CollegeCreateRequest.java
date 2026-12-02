package com.xdu.activity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CollegeCreateRequest(
        @NotBlank(message = "学院名称不能为空")
        @Size(min = 2, max = 100, message = "学院名称长度须为 2 至 100 个字符")
        String name,
        Integer sortOrder
) {
}
