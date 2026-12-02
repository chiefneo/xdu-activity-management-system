package com.xdu.activity.entity;

import java.time.LocalDateTime;

public class Poster {

    private Long id;
    private Long activityId;
    private Integer versionNo;
    private String publicCode;
    private LocalDateTime validFrom;
    private LocalDateTime validUntil;
    private Short isRevoked;
    private LocalDateTime generatedAt;

    /**
     * 校验宣传页是否有效：未撤销、为当前版本、且服务端时间在左闭右开 [validFrom, validUntil) 内。
     */
    public boolean isActive(int currentActivityPosterVersion, LocalDateTime now) {
        if (isRevoked != null && isRevoked == 1) {
            return false;
        }
        if (versionNo == null || versionNo != currentActivityPosterVersion) {
            return false;
        }
        return validFrom != null && validUntil != null
                && !now.isBefore(validFrom)
                && now.isBefore(validUntil);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }

    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

    public String getPublicCode() { return publicCode; }
    public void setPublicCode(String publicCode) { this.publicCode = publicCode; }

    public LocalDateTime getValidFrom() { return validFrom; }
    public void setValidFrom(LocalDateTime validFrom) { this.validFrom = validFrom; }

    public LocalDateTime getValidUntil() { return validUntil; }
    public void setValidUntil(LocalDateTime validUntil) { this.validUntil = validUntil; }

    public Short getIsRevoked() { return isRevoked; }
    public void setIsRevoked(Short isRevoked) { this.isRevoked = isRevoked; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}