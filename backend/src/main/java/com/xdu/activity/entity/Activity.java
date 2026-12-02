package com.xdu.activity.entity;

import java.time.LocalDateTime;

public class Activity {

    private Long id;
    private Long createdBy;
    private String name;
    private ActivityType type;
    private String intro;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String location;
    private LocalDateTime registrationStart;
    private LocalDateTime registrationDeadline;
    private Integer capacity;
    private String liveUrl;
    private LocalDateTime publishedAt;
    private Integer posterVersion;
    private Short isDeleted;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 非表字段：列表聚合查询时由 SQL 填充 */
    private Integer enrolledCount;

    /**
     * 按报告 3.4.4 优先级实时推导活动四类状态（不存静态状态字段）。
     */
    public ActivityStatus computeStatus(LocalDateTime now) {
        if (publishedAt == null) {
            return ActivityStatus.UNPUBLISHED;
        }
        if (endTime != null && !now.isBefore(endTime)) {
            return ActivityStatus.ENDED;
        }
        if (registrationDeadline != null && !now.isBefore(registrationDeadline)) {
            return ActivityStatus.CLOSED;
        }
        return ActivityStatus.REGISTERING;
    }

    /**
     * 已发布且在报名截止前、但尚未到达报名开始时刻时，列表展示“未开放”辅助标记。
     */
    public boolean isNotOpenYet(LocalDateTime now) {
        return computeStatus(now) == ActivityStatus.REGISTERING
                && registrationStart != null
                && now.isBefore(registrationStart);
    }

    public boolean isDeletedFlag() {
        return isDeleted != null && isDeleted == 1;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public ActivityType getType() { return type; }
    public void setType(ActivityType type) { this.type = type; }

    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public LocalDateTime getRegistrationStart() { return registrationStart; }
    public void setRegistrationStart(LocalDateTime registrationStart) { this.registrationStart = registrationStart; }

    public LocalDateTime getRegistrationDeadline() { return registrationDeadline; }
    public void setRegistrationDeadline(LocalDateTime registrationDeadline) { this.registrationDeadline = registrationDeadline; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }

    public String getLiveUrl() { return liveUrl; }
    public void setLiveUrl(String liveUrl) { this.liveUrl = liveUrl; }

    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }

    public Integer getPosterVersion() { return posterVersion; }
    public void setPosterVersion(Integer posterVersion) { this.posterVersion = posterVersion; }

    public Short getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Short isDeleted) { this.isDeleted = isDeleted; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Integer getEnrolledCount() { return enrolledCount; }
    public void setEnrolledCount(Integer enrolledCount) { this.enrolledCount = enrolledCount; }
}