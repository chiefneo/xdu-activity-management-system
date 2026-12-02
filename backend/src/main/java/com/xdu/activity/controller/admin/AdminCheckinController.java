package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.dto.CheckinPolicyRequest;
import com.xdu.activity.dto.CheckinPolicyResponse;
import com.xdu.activity.dto.CheckinStatsResponse;
import com.xdu.activity.dto.CheckinTokenResponse;
import com.xdu.activity.service.CheckinService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/activities/{activityId}")
public class AdminCheckinController {

    private final CheckinService checkinService;

    public AdminCheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @GetMapping("/checkin-policy")
    public Result<CheckinPolicyResponse> getPolicy(@PathVariable Long activityId) {
        return Result.ok(checkinService.getPolicyForAdmin(activityId));
    }

    @PutMapping("/checkin-policy")
    public Result<CheckinPolicyResponse> savePolicy(@PathVariable Long activityId,
                                                    @Valid @RequestBody CheckinPolicyRequest request) {
        return Result.ok("签到策略已保存，未到期旧动态令牌已自动撤销",
                checkinService.savePolicy(activityId, request));
    }

    @PostMapping("/checkin-tokens")
    public Result<CheckinTokenResponse> issueToken(@PathVariable Long activityId) {
        return Result.ok("动态签到令牌签发成功", checkinService.issueDynamicToken(activityId));
    }

    @GetMapping("/checkin-stats")
    public Result<CheckinStatsResponse> getStats(@PathVariable Long activityId) {
        return Result.ok(checkinService.getStatsForAdmin(activityId));
    }

    @GetMapping(value = "/checkin-qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> staticQr(@PathVariable Long activityId,
                                           @RequestParam(defaultValue = "280") int size) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(checkinService.generateStaticCheckinQr(activityId, size));
    }
}
