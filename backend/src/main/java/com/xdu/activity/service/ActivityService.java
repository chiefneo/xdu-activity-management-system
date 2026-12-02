package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.common.Result;
import com.xdu.activity.dto.ActivityCreateRequest;
import com.xdu.activity.dto.ActivityResponse;
import com.xdu.activity.dto.ActivityUpdateRequest;
import com.xdu.activity.dto.PageResult;
import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.ActivityStatus;
import com.xdu.activity.entity.ActivityType;
import com.xdu.activity.mapper.ActivityMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
public class ActivityService {

    private static final Pattern SCRIPT_STYLE_PATTERN =
            Pattern.compile("<(script|style)[^>]*>.*?</\\1>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");

    private final ActivityMapper activityMapper;
    private final IdGenerator idGenerator;

    public ActivityService(ActivityMapper activityMapper, IdGenerator idGenerator) {
        this.activityMapper = activityMapper;
        this.idGenerator = idGenerator;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ActivityResponse create(Long adminId, ActivityCreateRequest req) {
        String name = req.name().trim();
        String location = req.location().trim();
        String intro = sanitizeIntro(req.intro());
        String liveUrl = normalizeAndValidateLiveUrl(req.liveUrl());
        validateTimeOrder(req.registrationStart(), req.registrationDeadline(), req.startTime(), req.endTime());

        LocalDateTime now = nowSchoolTime();
        Activity activity = new Activity();
        activity.setId(idGenerator.nextId());
        activity.setCreatedBy(adminId);
        activity.setName(name);
        activity.setType(req.type());
        activity.setIntro(intro);
        activity.setStartTime(req.startTime());
        activity.setEndTime(req.endTime());
        activity.setLocation(location);
        activity.setRegistrationStart(req.registrationStart());
        activity.setRegistrationDeadline(req.registrationDeadline());
        activity.setCapacity(req.capacity());
        activity.setLiveUrl(liveUrl);
        activity.setPublishedAt(null);
        activity.setPosterVersion(0);
        activity.setIsDeleted((short) 0);
        activity.setVersion(0);
        activity.setCreatedAt(now);
        activity.setUpdatedAt(now);
        activity.setEnrolledCount(0);

        activityMapper.insert(activity);
        return ActivityResponse.from(activity, now, false);
    }

    public PageResult<ActivityResponse> queryPage(String type,
                                                  String status,
                                                  LocalDateTime startFrom,
                                                  LocalDateTime startTo,
                                                  String keyword,
                                                  int page,
                                                  int size) {
        if (startFrom != null && startTo != null && startFrom.isAfter(startTo)) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "筛选时间区间无效：开始时间不能晚于结束时间");
        }
        String normalizedType = normalizeEnumFilter(type, ActivityType.class, "无效的活动类型筛选参数");
        String normalizedStatus = normalizeEnumFilter(status, ActivityStatus.class, "无效的活动状态筛选参数");
        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));
        int offset = (safePage - 1) * safeSize;
        LocalDateTime now = nowSchoolTime();

        long total = activityMapper.countByFilter(
                normalizedType, normalizedStatus, startFrom, startTo, normalizedKeyword, now);
        List<ActivityResponse> records = total == 0
                ? List.of()
                : activityMapper.queryPageByFilter(
                        normalizedType, normalizedStatus, startFrom, startTo, normalizedKeyword, now, safeSize, offset)
                .stream()
                .map(a -> ActivityResponse.from(a, now, false))
                .toList();

        return new PageResult<>(total, safePage, safeSize, records);
    }

    public ActivityResponse getDetail(Long activityId) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        return ActivityResponse.from(activity, nowSchoolTime(), false);
    }

    /**
     * 任意状态编辑：先锁活动行，核对乐观锁 version 与已报名人数下界，更新后保留全部历史报名。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ActivityResponse update(Long activityId, ActivityUpdateRequest req) {
        String name = req.name().trim();
        String location = req.location().trim();
        String intro = sanitizeIntro(req.intro());
        String liveUrl = normalizeAndValidateLiveUrl(req.liveUrl());
        validateTimeOrder(req.registrationStart(), req.registrationDeadline(), req.startTime(), req.endTime());

        Activity existing = activityMapper.lockByIdForUpdate(activityId);
        if (existing == null || existing.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        if (!Objects.equals(existing.getVersion(), req.version())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_VERSION_OR_CAPACITY,
                    "活动已被其他操作修改，请刷新页面后重试",
                    Map.of("currentVersion", existing.getVersion())
            );
        }

        int enrolled = activityMapper.countRegistrationsByActivityId(activityId);
        if (req.capacity() < enrolled) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_VERSION_OR_CAPACITY,
                    "人数上限不能低于当前已报名人数（" + enrolled + "人）",
                    Map.of("enrolledCount", enrolled, "requestedCapacity", req.capacity())
            );
        }

        LocalDateTime now = nowSchoolTime();
        existing.setName(name);
        existing.setType(req.type());
        existing.setIntro(intro);
        existing.setStartTime(req.startTime());
        existing.setEndTime(req.endTime());
        existing.setLocation(location);
        existing.setRegistrationStart(req.registrationStart());
        existing.setRegistrationDeadline(req.registrationDeadline());
        existing.setCapacity(req.capacity());
        existing.setLiveUrl(liveUrl);
        existing.setUpdatedAt(now);

        int rows = activityMapper.updateWithOptimisticLock(existing, req.version());
        if (rows == 0) {
            throw new BusinessException(ErrorCode.CONFLICT_VERSION_OR_CAPACITY, "并发编辑冲突，请刷新后重试");
        }

        existing.setVersion(req.version() + 1);
        existing.setEnrolledCount(enrolled);
        boolean needRepublish = existing.getPublishedAt() != null;
        return ActivityResponse.from(existing, now, needRepublish);
    }

    /**
     * 任意状态软删除：先锁活动行，置 is_deleted=1 并联动撤销所有宣传页与动态令牌，历史报名保留供审计。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void softDelete(Long activityId) {
        Activity existing = activityMapper.lockByIdForUpdate(activityId);
        if (existing == null || existing.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        activityMapper.softDelete(activityId);
        activityMapper.revokePostersByActivityId(activityId);
        activityMapper.revokeTokensByActivityId(activityId);
    }

    static void validateTimeOrder(LocalDateTime regStart,
                                  LocalDateTime regDeadline,
                                  LocalDateTime startTime,
                                  LocalDateTime endTime) {
        if (!regStart.isBefore(regDeadline)
                || regDeadline.isAfter(startTime)
                || !startTime.isBefore(endTime)) {
            throw new BusinessException(
                    ErrorCode.INVALID_TIME_RANGE,
                    "时间设置不合法：须满足报名开始 < 报名截止 <= 活动开始 < 活动结束"
            );
        }
    }

    static String sanitizeIntro(String raw) {
        if (raw == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "活动简介不能为空");
        }
        String withoutScript = SCRIPT_STYLE_PATTERN.matcher(raw).replaceAll("");
        String plain = HTML_TAG_PATTERN.matcher(withoutScript).replaceAll("").trim();
        if (plain.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "活动简介清洗后不能为空");
        }
        return plain;
    }

    static String normalizeAndValidateLiveUrl(String liveUrl) {
        if (liveUrl == null || liveUrl.isBlank()) {
            return null;
        }
        String trimmed = liveUrl.trim();
        try {
            URI uri = URI.create(trimmed);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "直播链接必须为合法的 HTTPS 地址");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "直播链接格式不正确，须为合法的 HTTPS 地址");
        }
    }

    private <E extends Enum<E>> String normalizeEnumFilter(String raw, Class<E> enumType, String errorMsg) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase()).name();
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, errorMsg + "：" + raw);
        }
    }

    private LocalDateTime nowSchoolTime() {
        return LocalDateTime.now(Result.SCHOOL_ZONE);
    }
}