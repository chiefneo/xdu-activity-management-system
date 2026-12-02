package com.xdu.activity.dto;

import com.xdu.activity.entity.ActivityStatus;
import com.xdu.activity.entity.ActivityType;

import java.time.LocalDateTime;
import java.util.List;

public record PublicPosterDetailResponse(
        Long activityId,
        String publicCode,
        Integer posterVersion,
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
        boolean registrationOpen,
        ActivityStatus status,
        String liveUrl,
        LocalDateTime validFrom,
        LocalDateTime validUntil,
        List<AttachmentItem> attachments,
        List<CollegeItem> colleges
) {
    public record AttachmentItem(Long id, String originalName, String mimeType, Long fileSize) {}
    public record CollegeItem(Long id, String name) {}
}