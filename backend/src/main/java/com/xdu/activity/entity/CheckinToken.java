package com.xdu.activity.entity;

import java.time.LocalDateTime;

public class CheckinToken {

    private Long id;
    private Long activityId;
    private String tokenHash;
    private LocalDateTime issuedAt;
    private LocalDateTime expiresAt;
    private Short isRevoked;

    /**
     * 按服务端时钟校验令牌有效性：未撤销且 issuedAt <= now < expiresAt。
     */
    public boolean isValidAt(LocalDateTime now) {
        if (isRevoked != null && isRevoked == 1) {
            return false;
        }
        return issuedAt != null && expiresAt != null
                && !now.isBefore(issuedAt)
                && now.isBefore(expiresAt);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }

    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public Short getIsRevoked() { return isRevoked; }
    public void setIsRevoked(Short isRevoked) { this.isRevoked = isRevoked; }
}
