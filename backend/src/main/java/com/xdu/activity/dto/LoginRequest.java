package com.xdu.activity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "登录账号不能为空")
        @Size(max = 50, message = "登录账号长度不能超过 50 个字符")
        String username,

        @NotBlank(message = "登录密码不能为空")
        @Size(max = 100, message = "登录密码长度不能超过 100 个字符")
        String password
) {
}
