package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.common.Result;
import com.xdu.activity.config.AppProperties;
import com.xdu.activity.dto.PosterPublishRequest;
import com.xdu.activity.dto.PosterResponse;
import com.xdu.activity.dto.PublicPosterDetailResponse;
import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.Poster;
import com.xdu.activity.mapper.ActivityMapper;
import com.xdu.activity.mapper.AttachmentMapper;
import com.xdu.activity.mapper.CollegeMapper;
import com.xdu.activity.mapper.PosterMapper;
import com.xdu.activity.mapper.RegistrationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PosterService {

    private final ActivityMapper activityMapper;
    private final PosterMapper posterMapper;
    private final AttachmentMapper attachmentMapper;
    private final RegistrationMapper registrationMapper;
    private final CollegeMapper collegeMapper;
    private final QrCodeService qrCodeService;
    private final AppProperties appProperties;
    private final IdGenerator idGenerator;

    public PosterService(ActivityMapper activityMapper,
                         PosterMapper posterMapper,
                         AttachmentMapper attachmentMapper,
                         RegistrationMapper registrationMapper,
                         CollegeMapper collegeMapper,
                         QrCodeService qrCodeService,
                         AppProperties appProperties,
                         IdGenerator idGenerator) {
        this.activityMapper = activityMapper;
        this.posterMapper = posterMapper;
        this.attachmentMapper = attachmentMapper;
        this.registrationMapper = registrationMapper;
        this.collegeMapper = collegeMapper;
        this.qrCodeService = qrCodeService;
        this.appProperties = appProperties;
        this.idGenerator = idGenerator;
    }

    /**
     * 发布或重新生成宣传页：先锁活动行，撤销旧版宣传页，版本号递增，保留所有历史报名记录。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PosterResponse publishOrRegenerate(Long activityId, PosterPublishRequest req) {
        Activity activity = activityMapper.lockByIdForUpdate(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }

        LocalDateTime validFrom = (req != null && req.validFrom() != null)
                ? req.validFrom()
                : activity.getRegistrationStart();
        LocalDateTime validUntil = (req != null && req.validUntil() != null)
                ? req.validUntil()
                : activity.getRegistrationDeadline();
        if (validFrom == null || validUntil == null || !validFrom.isBefore(validUntil)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "宣传页有效期结束时间必须晚于开始时间");
        }

        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);
        int nextVersion = (activity.getPosterVersion() == null ? 0 : activity.getPosterVersion()) + 1;

        posterMapper.revokeAllByActivityId(activityId);

        Poster poster = new Poster();
        poster.setId(idGenerator.nextId());
        poster.setActivityId(activityId);
        poster.setVersionNo(nextVersion);
        poster.setPublicCode(idGenerator.nextSecureCode("p_", 10));
        poster.setValidFrom(validFrom);
        poster.setValidUntil(validUntil);
        poster.setIsRevoked((short) 0);
        poster.setGeneratedAt(now);
        posterMapper.insert(poster);

        activityMapper.updatePublishedPoster(activityId, nextVersion, now);
        return PosterResponse.from(poster, appProperties.getPublicBaseUrl());
    }

    public PosterResponse getLatestForAdmin(Long activityId) {
        Poster poster = posterMapper.findLatestActiveByActivityId(activityId);
        return poster == null ? null : PosterResponse.from(poster, appProperties.getPublicBaseUrl());
    }

    public List<PosterResponse> listHistoryForAdmin(Long activityId) {
        return posterMapper.listByActivityId(activityId).stream()
                .map(p -> PosterResponse.from(p, appProperties.getPublicBaseUrl()))
                .toList();
    }

    public PublicPosterDetailResponse getPublicPosterDetail(String publicCode) {
        Poster poster = posterMapper.findByPublicCode(publicCode.trim());
        if (poster == null) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "宣传页不存在或已失效");
        }
        Activity activity = activityMapper.findById(poster.getActivityId());
        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);
        if (activity == null || activity.isDeletedFlag() || activity.getPublishedAt() == null) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "该活动已下线或已被删除");
        }
        if (poster.getIsRevoked() != null && poster.getIsRevoked() == 1
                || !poster.getVersionNo().equals(activity.getPosterVersion())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "该宣传页版本已失效，请联系活动管理员获取最新链接");
        }
        if (now.isBefore(poster.getValidFrom())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "宣传页尚未到达开放有效期，请稍后再试");
        }
        if (!now.isBefore(poster.getValidUntil())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "该宣传页已过有效期，报名入口已关闭");
        }

        int enrolled = registrationMapper.countByActivityId(activity.getId());
        int cap = activity.getCapacity();
        int remaining = Math.max(0, cap - enrolled);
        boolean regOpen = !now.isBefore(activity.getRegistrationStart())
                && now.isBefore(activity.getRegistrationDeadline())
                && remaining > 0;

        List<PublicPosterDetailResponse.AttachmentItem> attachments = attachmentMapper.listByActivityId(activity.getId())
                .stream()
                .map(a -> new PublicPosterDetailResponse.AttachmentItem(
                        a.getId(), a.getOriginalName(), a.getMimeType(), a.getFileSize()))
                .toList();

        List<PublicPosterDetailResponse.CollegeItem> colleges = collegeMapper.listEnabled()
                .stream()
                .map(c -> new PublicPosterDetailResponse.CollegeItem(c.getId(), c.getName()))
                .toList();

        return new PublicPosterDetailResponse(
                activity.getId(),
                poster.getPublicCode(),
                poster.getVersionNo(),
                activity.getName(),
                activity.getType(),
                activity.getIntro(),
                activity.getStartTime(),
                activity.getEndTime(),
                activity.getLocation(),
                activity.getRegistrationStart(),
                activity.getRegistrationDeadline(),
                cap,
                enrolled,
                remaining,
                enrolled >= cap,
                regOpen,
                activity.computeStatus(now),
                activity.getLiveUrl(),
                poster.getValidFrom(),
                poster.getValidUntil(),
                attachments,
                colleges
        );
    }

    public byte[] generatePosterQrPng(String publicCode, int size) {
        Poster poster = posterMapper.findByPublicCode(publicCode.trim());
        if (poster == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "宣传页不存在");
        }
        String shareUrl = PosterResponse.from(poster, appProperties.getPublicBaseUrl()).shareUrl();
        return qrCodeService.generatePng(shareUrl, size);
    }
}