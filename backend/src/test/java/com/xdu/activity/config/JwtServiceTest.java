package com.xdu.activity.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void issueAndParseValidToken() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("unit-test-secret-key-2026");
        props.getJwt().setExpireSeconds(3600);
        JwtService jwtService = new JwtService(props, new ObjectMapper());

        AdminPrincipal input = new AdminPrincipal(1001L, "admin", "张老师");
        String token = jwtService.issueToken(input);
        assertEquals(3, token.split("\\.").length);

        AdminPrincipal parsed = jwtService.parseToken(token);
        assertEquals(1001L, parsed.adminId());
        assertEquals("admin", parsed.username());
        assertEquals("张老师", parsed.displayName());
    }

    @Test
    void rejectTamperedToken() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("unit-test-secret-key-2026");
        JwtService jwtService = new JwtService(props, new ObjectMapper());

        String token = jwtService.issueToken(new AdminPrincipal(1001L, "admin", "张老师"));
        String tampered = token.substring(0, token.length() - 2) + "xx";

        BusinessException ex = assertThrows(BusinessException.class, () -> jwtService.parseToken(tampered));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    void rejectExpiredToken() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("unit-test-secret-key-2026");
        props.getJwt().setExpireSeconds(-10);
        JwtService jwtService = new JwtService(props, new ObjectMapper());

        String token = jwtService.issueToken(new AdminPrincipal(1001L, "admin", "张老师"));
        BusinessException ex = assertThrows(BusinessException.class, () -> jwtService.parseToken(token));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("过期"));
    }
}
