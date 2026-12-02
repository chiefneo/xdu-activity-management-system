package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.config.AdminPrincipal;
import com.xdu.activity.config.JwtService;
import com.xdu.activity.dto.LoginRequest;
import com.xdu.activity.dto.LoginResponse;
import com.xdu.activity.entity.Admin;
import com.xdu.activity.mapper.AdminMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AdminMapper adminMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.adminMapper = adminMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        Admin admin = adminMapper.findByUsername(username);
        if (admin == null || !admin.isEnabled() || !passwordEncoder.matches(request.password(), admin.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号或密码错误，或该管理员账号已被禁用");
        }
        AdminPrincipal principal = new AdminPrincipal(admin.getId(), admin.getUsername(), admin.getDisplayName());
        String token = jwtService.issueToken(principal);
        return new LoginResponse(
                token,
                jwtService.getExpireSeconds(),
                new LoginResponse.AdminProfile(admin.getId(), admin.getUsername(), admin.getDisplayName())
        );
    }
}
