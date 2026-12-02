package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.dto.CollegeCreateRequest;
import com.xdu.activity.entity.College;
import com.xdu.activity.service.CollegeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/colleges")
public class AdminCollegeController {

    private final CollegeService collegeService;

    public AdminCollegeController(CollegeService collegeService) {
        this.collegeService = collegeService;
    }

    @GetMapping
    public Result<List<College>> listAll() {
        return Result.ok(collegeService.listAll());
    }

    @PostMapping
    public Result<College> create(@Valid @RequestBody CollegeCreateRequest request) {
        return Result.ok("学院添加成功", collegeService.create(request));
    }

    @PatchMapping("/{id}/enabled")
    public Result<College> toggleEnabled(@PathVariable Long id, @RequestParam boolean enabled) {
        return Result.ok(enabled ? "学院已启用" : "学院已停用", collegeService.toggleEnabled(id, enabled));
    }
}
