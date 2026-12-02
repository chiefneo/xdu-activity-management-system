package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.common.Result;
import com.xdu.activity.dto.AdminRegistrationResponse;
import com.xdu.activity.dto.RegisterRequest;
import com.xdu.activity.dto.RegistrationReceiptResponse;
import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.College;
import com.xdu.activity.entity.Poster;
import com.xdu.activity.entity.Registration;
import com.xdu.activity.mapper.ActivityMapper;
import com.xdu.activity.mapper.CollegeMapper;
import com.xdu.activity.mapper.PosterMapper;
import com.xdu.activity.mapper.RegistrationMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class RegistrationService {

    private static final Pattern CN_PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final PosterMapper posterMapper;
    private final ActivityMapper activityMapper;
    private final CollegeMapper collegeMapper;
    private final RegistrationMapper registrationMapper;
    private final IdGenerator idGenerator;

    public RegistrationService(PosterMapper posterMapper,
                               ActivityMapper activityMapper,
                               CollegeMapper collegeMapper,
                               RegistrationMapper registrationMapper,
                               IdGenerator idGenerator) {
        this.posterMapper = posterMapper;
        this.activityMapper = activityMapper;
        this.collegeMapper = collegeMapper;
        this.registrationMapper = registrationMapper;
        this.idGenerator = idGenerator;
    }

    /**
     * 免注册高并发报名核心事务：
     * 1. 先校验并规范化姓名与手机号；
     * 2. SELECT t_activity FOR UPDATE 锁定目标活动行（统一锁序防死锁）；
     * 3. 核验活动未删除、宣传页为当前有效版本、左闭右开报名区间、学院启用状态、同号去重与剩余名额；
     * 4. 写入 t_registration，数据库 UQ(activity_id, phone) 做最后一道并发去重防线。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RegistrationReceiptResponse registerByPublicCode(String publicCode, RegisterRequest req) {
        String name = normalizeAndValidateName(req.name());
        String phone = normalizeAndValidatePhone(req.phone());

        Poster poster = posterMapper.findByPublicCode(publicCode.trim());
        if (poster == null) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "宣传页不存在或已失效");
        }

        // 统一加锁顺序：先锁 t_activity 主行
        Activity activity = activityMapper.lockByIdForUpdate(poster.getActivityId());
        LocalDateTime now = LocalDateTime.now(Result.SCHOOL_ZONE);

        if (activity == null || activity.isDeletedFlag() || activity.getPublishedAt() == null) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "该活动未发布或已被删除，无法报名");
        }
        if (!poster.isActive(activity.getPosterVersion(), now)) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "该宣传页版本已失效或不在有效期内");
        }
        if (now.isBefore(activity.getRegistrationStart())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "尚未到达报名开始时间，请稍后再试");
        }
        if (!now.isBefore(activity.getRegistrationDeadline())) {
            throw new BusinessException(ErrorCode.POSTER_OR_ACTIVITY_GONE, "报名已截止，无法继续提交");
        }

        College college = collegeMapper.findById(req.collegeId());
        if (college == null || !college.isSelectable()) {
            throw new BusinessException(ErrorCode.INVALID_COLLEGE, "所选学院不存在或已停用，请重新选择");
        }

        if (registrationMapper.findByActivityIdAndPhone(activity.getId(), phone) != null) {
            throw new BusinessException(ErrorCode.DUPLICATE_REGISTRATION, "该手机号已报名本活动，请勿重复提交");
        }

        int currentEnrolled = registrationMapper.countByActivityId(activity.getId());
        if (currentEnrolled >= activity.getCapacity()) {
            throw new BusinessException(ErrorCode.CAPACITY_FULL, "活动报名名额已满");
        }

        Registration reg = new Registration();
        reg.setId(idGenerator.nextId());
        reg.setActivityId(activity.getId());
        reg.setName(name);
        reg.setPhone(phone);
        reg.setCollegeId(college.getId());
        reg.setRegisteredAt(now);

        try {
            registrationMapper.insert(reg);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.DUPLICATE_REGISTRATION, "该手机号已报名本活动，请勿重复提交");
        }

        return new RegistrationReceiptResponse(
                reg.getId(),
                activity.getId(),
                activity.getName(),
                reg.getName(),
                reg.maskedPhone(),
                college.getName(),
                reg.getRegisteredAt()
        );
    }

    public List<AdminRegistrationResponse> listByActivityForAdmin(Long activityId, boolean revealFullPhone) {
        Activity activity = activityMapper.findById(activityId);
        if (activity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "活动不存在");
        }
        return registrationMapper.listByActivityId(activityId).stream()
                .map(r -> AdminRegistrationResponse.from(r, revealFullPhone))
                .toList();
    }

    static String normalizeAndValidateName(String raw) {
        if (raw == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "姓名不能为空");
        }
        // 同时去除半角与全角首尾空白
        String normalized = raw.replace('\u3000', ' ').trim();
        if (normalized.length() < 2 || normalized.length() > 50) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "姓名去除空白后长度须为 2 至 50 个字符");
        }
        return normalized;
    }

    static String normalizeAndValidatePhone(String raw) {
        if (raw == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "手机号不能为空");
        }
        String normalized = raw.replaceAll("[\\s\\-\u3000]+", "");
        if (!CN_PHONE_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请输入合法的 11 位大陆手机号");
        }
        return normalized;
    }
}