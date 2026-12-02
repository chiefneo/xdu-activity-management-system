package com.xdu.activity.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CheckinPolicy {

    private Long activityId;
    private CheckinMode mode;
    private LocalDateTime openTime;
    private LocalDateTime closeTime;
    private BigDecimal centerLat;
    private BigDecimal centerLng;
    private Integer radiusM;
    private Integer maxAccuracyM;
    private Integer refreshSeconds;
    private LocalDateTime updatedAt;

    public boolean requiresDynamic() {
        return mode != null && mode.requiresDynamic();
    }

    public boolean requiresGeo() {
        return mode != null && mode.requiresGeo();
    }

    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }

    public CheckinMode getMode() { return mode; }
    public void setMode(CheckinMode mode) { this.mode = mode; }

    public LocalDateTime getOpenTime() { return openTime; }
    public void setOpenTime(LocalDateTime openTime) { this.openTime = openTime; }

    public LocalDateTime getCloseTime() { return closeTime; }
    public void setCloseTime(LocalDateTime closeTime) { this.closeTime = closeTime; }

    public BigDecimal getCenterLat() { return centerLat; }
    public void setCenterLat(BigDecimal centerLat) { this.centerLat = centerLat; }

    public BigDecimal getCenterLng() { return centerLng; }
    public void setCenterLng(BigDecimal centerLng) { this.centerLng = centerLng; }

    public Integer getRadiusM() { return radiusM; }
    public void setRadiusM(Integer radiusM) { this.radiusM = radiusM; }

    public Integer getMaxAccuracyM() { return maxAccuracyM; }
    public void setMaxAccuracyM(Integer maxAccuracyM) { this.maxAccuracyM = maxAccuracyM; }

    public Integer getRefreshSeconds() { return refreshSeconds; }
    public void setRefreshSeconds(Integer refreshSeconds) { this.refreshSeconds = refreshSeconds; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
