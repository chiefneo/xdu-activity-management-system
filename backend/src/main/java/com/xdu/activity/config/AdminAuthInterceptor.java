package com.xdu.activity.config;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.entity.Admin;
import com.xdu.activity.mapper.AdminMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 保护所有 /api/admin/** 管理端接口的无状态 JWT 鉴权拦截器。
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_ADMIN = "XDU_ADMIN_PRINCIPAL";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AdminMapper adminMapper;

    public AdminAuthInterceptor(JwtService jwtService, AdminMapper adminMapper) {
        this.jwtService = jwtService;
        this.adminMapper = adminMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "请先登录管理员账号");
        }
        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        AdminPrincipal principal = jwtService.parseToken(token);

        Admin admin = adminMapper.findById(principal.adminId());
        if (admin == null || !admin.isEnabled()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "管理员账号不存在或已被禁用");
        }

        request.setAttribute(ATTR_ADMIN, new AdminPrincipal(admin.getId(), admin.getUsername(), admin.getDisplayName()));
        return true;
    }
}
