package com.xdu.activity.dto;

import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.ActivityStatus;
import com.xdu.activity.entity.ActivityType;

import java.time.LocalDateTime;

public record ActivityResponse(
        Long id,
        String name,
        ActivityType type,
        String intro,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String location,
        LocalDateTime registrationStart,
        LocalDateTime registrationDeadline,
        Integer capacity,
        int enrolledCount,
        int remainingSeats,
        boolean isFull,
        String liveUrl,
        LocalDateTime publishedAt,
        Integer posterVersion,
        Integer version,
        ActivityStatus status,
        boolean notOpenYet,
        boolean needRepublish,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ActivityResponse from(Activity a, LocalDateTime now, boolean needRepublish) {
        int enrolled = a.getEnrolledCount() == null ? 0 : a.getEnrolledCount();
        int cap = a.getCapacity() == null ? 0 : a.getCapacity();
        int remaining = Math.max(0, cap - enrolled);
        return new ActivityResponse(
                a.getId(),
                a.getName(),
                a.getType(),
                a.getIntro(),
                a.getStartTime(),
                a.getEndTime(),
                a.getLocation(),
                a.getRegistrationStart(),
                a.getRegistrationDeadline(),
                cap,
                enrolled,
                remaining,
                enrolled >= cap && cap > 0,
                a.getLiveUrl(),
                a.getPublishedAt(),
                a.getPosterVersion(),
                a.getVersion(),
                a.computeStatus(now),
                a.isNotOpenYet(now),
                needRepublish,
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}