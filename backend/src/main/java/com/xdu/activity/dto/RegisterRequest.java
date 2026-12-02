package com.xdu.activity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RegisterRequest(
        @NotBlank(message = "姓名不能为空")
        String name,

        @NotBlank(message = "手机号不能为空")
        String phone,

        @NotNull(message = "请选择所属学院")
        Long collegeId
) {
}