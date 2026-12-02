package com.xdu.activity.dto;

public record LoginResponse(
        String token,
        long expiresIn,
        AdminProfile admin
) {
    public record AdminProfile(Long id, String username, String displayName) {
    }
}
