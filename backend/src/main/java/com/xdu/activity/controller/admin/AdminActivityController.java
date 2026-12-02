package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.config.AdminAuthInterceptor;
import com.xdu.activity.config.AdminPrincipal;
import com.xdu.activity.dto.ActivityCreateRequest;
import com.xdu.activity.dto.ActivityResponse;
import com.xdu.activity.dto.ActivityUpdateRequest;
import com.xdu.activity.dto.PageResult;
import com.xdu.activity.service.ActivityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/admin/activities")
public class AdminActivityController {

    private final ActivityService activityService;

    public AdminActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @PostMapping
    public Result<ActivityResponse> create(@Valid @RequestBody ActivityCreateRequest request,
                                           HttpServletRequest httpRequest) {
        AdminPrincipal principal = (AdminPrincipal) httpRequest.getAttribute(AdminAuthInterceptor.ATTR_ADMIN);
        return Result.ok("活动创建成功", activityService.create(principal.adminId(), request));
    }

    @GetMapping
    public Result<PageResult<ActivityResponse>> queryPage(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTo,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok("查询成功",
                activityService.queryPage(type, status, startFrom, startTo, keyword, page, size));
    }

    @GetMapping("/{activityId}")
    public Result<ActivityResponse> getDetail(@PathVariable Long activityId) {
        return Result.ok(activityService.getDetail(activityId));
    }

    @PutMapping("/{activityId}")
    public Result<ActivityResponse> update(@PathVariable Long activityId,
                                           @Valid @RequestBody ActivityUpdateRequest request) {
        ActivityResponse updated = activityService.update(activityId, request);
        String msg = updated.needRepublish()
                ? "活动更新成功，已保留全部历史报名记录，建议重新生成宣传页"
                : "活动更新成功";
        return Result.ok(msg, updated);
    }

    @DeleteMapping("/{activityId}")
    public Result<Void> delete(@PathVariable Long activityId) {
        activityService.softDelete(activityId);
        return Result.ok("活动已删除，公开报名与签到入口已关闭，历史数据已保留供审计", null);
    }
}