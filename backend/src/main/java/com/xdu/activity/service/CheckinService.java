package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.common.Result;
import com.xdu.activity.config.AppProperties;
import com.xdu.activity.dto.CheckinPolicyRequest;
import com.xdu.activity.dto.CheckinPolicyResponse;
import com.xdu.activity.dto.CheckinReceiptResponse;
import com.xdu.activity.dto.CheckinStatsResponse;
import com.xdu.activity.dto.CheckinSubmitRequest;
import com.xdu.activity.dto.CheckinTokenResponse;
import com.xdu.activity.dto.PublicCheckinInfoResponse;
import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.Checkin;
import com.xdu.activity.entity.CheckinMode;
import com.xdu.activity.entity.CheckinPolicy;
import com.xdu.activity.entity.CheckinToken;
import com.xdu.activity.entity.Registration;
import com.xdu.activity.mapper.ActivityMapper;
import com.xdu.activity.mapper.CheckinMapper;
import com.xdu.activity.mapper.CheckinPolicyMapper;
import com.xdu.activity.mapper.CheckinTokenMapper;
import com.xdu.activity.mapper.RegistrationMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.time.temporal.ChronoUnit;
@Service
public class CheckinService {

    public static final int DYNAMIC_REFRESH_SECONDS = 30;

    private final ActivityMapper activityMapper;
    private final CheckinPolicyMapper policyMapper;
    private final CheckinTokenMapper tokenMapper;
    private final CheckinMapper checkinMapper;
    private final RegistrationMapper registrationMapper;
    private final GeoService geoService;
    private final QrCodeService qrCodeService;
    private final AppProperties appProperties;
    private final IdGenerator idGenerator;

    public CheckinService(ActivityMapper activityMapper,
                          CheckinPolicyMapper policyMapper,
                          CheckinTokenMapper tokenMapper,
                          CheckinMapper checkinMapper,
                          RegistrationMapper registrationMapper,
                          GeoService geoService,
                          QrCodeService qrCodeService,
                          AppProperties appProperties,
                          IdGenerator idGenerator) {
        this.activityMapper = activityMapper;
        this.policyMapper = policyMapper;
        this.tokenMapper = tokenMapper;
        this.checkinMapper = checkinMapper;
        this.registrationMapper = registrationMapper;
        this.geoService = geoService;
        this.qrCodeService = qrCodeService;
        this.appProperties = appProperties;
        this.idGenerator = idGenerator;
    }

    public CheckinPolicyResponse getPolicyForAdmin(Long activityId) {
        CheckinPolicy policy = policyMapper.findByActivityId(activityId);
        return policy == null ? null : CheckinPolicyResponse.from(policy, appProperties.getPublicBaseUrl());
    }

    /**
     * 配置或更新签到策略：先锁活动行，校验参数，保存策略并撤销旧未到期动态令牌。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckinPolicyResponse savePolicy(Long activityId, CheckinPolicyRequest req) {
        Activity activity = activityMapper.lockByIdForUpdate(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        if (!req.openTime().isBefore(req.closeTime())) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "签到结束时间必须晚于开放时间");
        }

        CheckinMode mode = req.mode();
        BigDecimal lat = null;
        BigDecimal lng = null;
        Integer radius = null;
        Integer maxAcc = null;

        if (mode.requiresGeo()) {
            validateGeoPolicyParams(req.centerLat(), req.centerLng(), req.radiusM(), req.maxAccuracyM());
            lat = req.centerLat();
            lng = req.centerLng();
            radius = req.radiusM();
            maxAcc = req.maxAccuracyM();
        }

        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);
        CheckinPolicy policy = new CheckinPolicy();
        policy.setActivityId(activityId);
        policy.setMode(mode);
        policy.setOpenTime(req.openTime());
        policy.setCloseTime(req.closeTime());
        policy.setCenterLat(lat);
        policy.setCenterLng(lng);
        policy.setRadiusM(radius);
        policy.setMaxAccuracyM(maxAcc);
        policy.setRefreshSeconds(DYNAMIC_REFRESH_SECONDS);
        policy.setUpdatedAt(now);

        policyMapper.upsert(policy);
        // 策略变更即时撤销旧未到期动态令牌，防止按旧模式继续提交
        tokenMapper.revokeAllByActivityId(activityId);
        return CheckinPolicyResponse.from(policy, appProperties.getPublicBaseUrl());
    }

    /**
     * 为 DYNAMIC / BOTH 模式签发 30 秒动态令牌：明文返回前端生成大屏二维码，数据库仅存 SHA-256 摘要。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckinTokenResponse issueDynamicToken(Long activityId) {
        Activity activity = activityMapper.lockByIdForUpdate(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        CheckinPolicy policy = policyMapper.findByActivityId(activityId);
        if (policy == null || !policy.requiresDynamic()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前活动未启用动态二维码签到模式，请先配置策略");
        }

        LocalDateTime issuedAt = LocalDateTime.now(Result.SCHOOL_ZONE).truncatedTo(ChronoUnit.SECONDS);
        LocalDateTime expiresAt = issuedAt.plusSeconds(DYNAMIC_REFRESH_SECONDS);
        String rawToken = idGenerator.nextSecureCode("tk_", 16);
        String tokenHash = idGenerator.sha256Hex(rawToken);

        CheckinToken token = new CheckinToken();
        token.setId(idGenerator.nextId());
        token.setActivityId(activityId);
        token.setTokenHash(tokenHash);
        token.setIssuedAt(issuedAt);
        token.setExpiresAt(expiresAt);
        token.setIsRevoked((short) 0);
        tokenMapper.insert(token);

        String base = trimTrailingSlash(appProperties.getPublicBaseUrl());
        String checkinUrl = base + "/checkin/" + activityId + "?t=" + rawToken;
        byte[] png = qrCodeService.generatePng(checkinUrl, 340);
        String qrDataUrl = "data:image/png;base64," + Base64.getEncoder().encodeToString(png);

        return new CheckinTokenResponse(
                token.getId(),
                rawToken,
                checkinUrl,
                qrDataUrl,
                issuedAt,
                expiresAt,
                DYNAMIC_REFRESH_SECONDS
        );
    }

    public byte[] generateStaticCheckinQr(Long activityId, int size) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在或已被删除");
        }
        String url = trimTrailingSlash(appProperties.getPublicBaseUrl()) + "/checkin/" + activityId;
        return qrCodeService.generatePng(url, size);
    }

    public CheckinStatsResponse getStatsForAdmin(Long activityId) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在");
        }
        int enrolled = registrationMapper.countByActivityId(activityId);
        int checkedIn = checkinMapper.countByActivityId(activityId);
        BigDecimal rate = enrolled == 0
                ? null
                : BigDecimal.valueOf(checkedIn * 100.0 / enrolled).setScale(1, RoundingMode.HALF_UP);
        return new CheckinStatsResponse(activityId, activity.getName(), enrolled, checkedIn, rate);
    }

    public PublicCheckinInfoResponse getPublicCheckinInfo(Long activityId) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "活动不存在或已被删除");
        }
        CheckinPolicy policy = policyMapper.findByActivityId(activityId);
        if (policy == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该活动尚未开启签到配置");
        }
        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);
        boolean open = !now.isBefore(policy.getOpenTime()) && now.isBefore(policy.getCloseTime());
        return new PublicCheckinInfoResponse(
                activity.getId(),
                activity.getName(),
                activity.getLocation(),
                policy.getMode(),
                policy.getOpenTime(),
                policy.getCloseTime(),
                open,
                policy.requiresDynamic(),
                policy.requiresGeo(),
                policy.getRadiusM(),
                policy.getMaxAccuracyM()
        );
    }

    /**
     * 现场防作弊签到核心事务（支持 BASIC / DYNAMIC / GEO / BOTH，严禁静默降级）。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckinReceiptResponse submitCheckin(Long activityId, CheckinSubmitRequest req) {
        String phone = RegistrationService.normalizeAndValidatePhone(req.phone());

        // 统一锁序：先锁 t_activity 主行
        Activity activity = activityMapper.lockByIdForUpdate(activityId);
        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);
        Instant serverInstant = Instant.now();

        if (activity == null || activity.isDeletedFlag()) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "活动已删除或不存在，无法签到");
        }

        CheckinPolicy policy = policyMapper.findByActivityId(activityId);
        if (policy == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该活动尚未配置签到策略");
        }
        if (now.isBefore(policy.getOpenTime())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "尚未到达签到开放时间");
        }
        if (!now.isBefore(policy.getCloseTime())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "现场签到已结束");
        }

        Registration reg = registrationMapper.findByActivityIdAndPhone(activityId, phone);
        if (reg == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "未查到该手机号的报名记录，请核对报名手机号");
        }
        if (checkinMapper.findByRegistrationId(reg.getId()) != null) {
            throw new BusinessException(ErrorCode.DUPLICATE_CHECKIN, "您已完成本活动签到，无需重复提交");
        }

        CheckinMode mode = policy.getMode();
        Long matchedTokenId = null;
        if (mode.requiresDynamic()) {
            matchedTokenId = verifyDynamicToken(activityId, req.token(), now);
        }

        BigDecimal distanceM = null;
        BigDecimal lat = null;
        BigDecimal lng = null;
        BigDecimal acc = null;
        if (mode.requiresGeo()) {
            distanceM = geoService.verifyAndComputeDistance(
                    policy, req.latitude(), req.longitude(), req.accuracyM(), req.capturedAt(), serverInstant);
            lat = req.latitude();
            lng = req.longitude();
            acc = req.accuracyM();
        }

        Checkin checkin = new Checkin();
        checkin.setId(idGenerator.nextId());
        checkin.setRegistrationId(reg.getId());
        checkin.setTokenId(matchedTokenId);
        checkin.setMethod(mode);
        checkin.setCheckedAt(now);
        checkin.setLatitude(lat);
        checkin.setLongitude(lng);
        checkin.setAccuracyM(acc);
        checkin.setDistanceM(distanceM);

        try {
            checkinMapper.insert(checkin);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.DUPLICATE_CHECKIN, "您已完成本活动签到，无需重复提交");
        }

        return new CheckinReceiptResponse(
                checkin.getId(),
                activity.getId(),
                activity.getName(),
                reg.getName(),
                reg.maskedPhone(),
                mode,
                distanceM,
                acc,
                now
        );
    }

    private Long verifyDynamicToken(Long activityId, String rawToken, LocalDateTime now) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_CHECKIN_TOKEN, "缺少现场动态二维码令牌，请扫描会场大屏最新二维码");
        }
        String hash = idGenerator.sha256Hex(rawToken.trim());
        CheckinToken token = tokenMapper.findByTokenHash(hash);
        if (token == null || !token.getActivityId().equals(activityId)) {
            throw new BusinessException(ErrorCode.INVALID_CHECKIN_TOKEN, "动态签到二维码无效或不属于本活动，请重新扫码");
        }
        if (!token.isValidAt(now)) {
            throw new BusinessException(ErrorCode.INVALID_CHECKIN_TOKEN, "动态二维码已超过 30 秒有效期或已撤销，请扫描大屏最新二维码");
        }
        return token.getId();
    }

    static void validateGeoPolicyParams(BigDecimal lat, BigDecimal lng, Integer radiusM, Integer maxAccuracyM) {
        if (lat == null || lng == null || radiusM == null || maxAccuracyM == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "启用定位签到必须填写会场经纬度、围栏半径和精度阈值");
        }
        if (lat.doubleValue() < -90.0 || lat.doubleValue() > 90.0
                || lng.doubleValue() < -180.0 || lng.doubleValue() > 180.0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "会场经纬度超出合法范围（纬度 -90~90，经度 -180~180）");
        }
        if (radiusM <= 0 || maxAccuracyM <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "围栏半径与允许精度阈值必须为正整数");
        }
    }

    private String trimTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
