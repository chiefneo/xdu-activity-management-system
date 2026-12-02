package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.dto.PosterPublishRequest;
import com.xdu.activity.dto.PosterResponse;
import com.xdu.activity.service.PosterService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/activities/{activityId}/posters")
public class AdminPosterController {

    private final PosterService posterService;

    public AdminPosterController(PosterService posterService) {
        this.posterService = posterService;
    }

    @PostMapping
    public Result<PosterResponse> publish(@PathVariable Long activityId,
                                          @RequestBody(required = false) PosterPublishRequest request) {
        PosterResponse resp = posterService.publishOrRegenerate(activityId, request);
        String msg = resp.versionNo() > 1
                ? "宣传页已重新生成（v" + resp.versionNo() + "），旧版本已失效且原有报名记录完整保留"
                : "宣传页发布成功";
        return Result.ok(msg, resp);
    }

    @GetMapping("/latest")
    public Result<PosterResponse> latest(@PathVariable Long activityId) {
        return Result.ok(posterService.getLatestForAdmin(activityId));
    }

    @GetMapping
    public Result<List<PosterResponse>> history(@PathVariable Long activityId) {
        return Result.ok(posterService.listHistoryForAdmin(activityId));
    }
}