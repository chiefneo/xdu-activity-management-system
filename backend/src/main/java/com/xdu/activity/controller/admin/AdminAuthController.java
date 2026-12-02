package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.config.AdminAuthInterceptor;
import com.xdu.activity.config.AdminPrincipal;
import com.xdu.activity.dto.LoginRequest;
import com.xdu.activity.dto.LoginResponse;
import com.xdu.activity.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AuthService authService;

    public AdminAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok("登录成功", authService.login(request));
    }

    @GetMapping("/me")
    public Result<LoginResponse.AdminProfile> me(HttpServletRequest request) {
        AdminPrincipal principal = (AdminPrincipal) request.getAttribute(AdminAuthInterceptor.ATTR_ADMIN);
        return Result.ok(new LoginResponse.AdminProfile(
                principal.adminId(), principal.username(), principal.displayName()));
    }
}
