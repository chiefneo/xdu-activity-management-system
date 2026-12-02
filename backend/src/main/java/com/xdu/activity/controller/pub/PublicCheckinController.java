package com.xdu.activity.controller.pub;

import com.xdu.activity.common.Result;
import com.xdu.activity.dto.CheckinReceiptResponse;
import com.xdu.activity.dto.CheckinSubmitRequest;
import com.xdu.activity.dto.PublicCheckinInfoResponse;
import com.xdu.activity.service.CheckinService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/activities/{activityId}")
public class PublicCheckinController {

    private final CheckinService checkinService;

    public PublicCheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @GetMapping("/checkin-info")
    public ResponseEntity<Result<PublicCheckinInfoResponse>> info(@PathVariable Long activityId) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Result.ok(checkinService.getPublicCheckinInfo(activityId)));
    }

    @PostMapping("/checkins")
    public Result<CheckinReceiptResponse> submit(@PathVariable Long activityId,
                                                 @Valid @RequestBody CheckinSubmitRequest request) {
        return Result.ok("现场签到成功", checkinService.submitCheckin(activityId, request));
    }
}
