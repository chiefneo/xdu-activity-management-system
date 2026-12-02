package com.xdu.activity.controller.pub;

import com.xdu.activity.common.Result;
import com.xdu.activity.entity.College;
import com.xdu.activity.service.CollegeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicHealthController {

    private final CollegeService collegeService;

    public PublicHealthController(CollegeService collegeService) {
        this.collegeService = collegeService;
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("service", "xdu-activity-backend");
        data.put("serverTime", OffsetDateTime.now(Result.SCHOOL_ZONE).toString());
        return Result.ok(data);
    }

    @GetMapping("/colleges")
    public Result<List<College>> listEnabledColleges() {
        return Result.ok(collegeService.listEnabled());
    }
}
