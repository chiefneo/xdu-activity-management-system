package com.xdu.activity.controller.admin;

import com.xdu.activity.common.Result;
import com.xdu.activity.dto.AdminRegistrationResponse;
import com.xdu.activity.service.RegistrationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/activities/{activityId}/registrations")
public class AdminRegistrationController {

    private final RegistrationService registrationService;

    public AdminRegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping
    public Result<List<AdminRegistrationResponse>> list(
            @PathVariable Long activityId,
            @RequestParam(defaultValue = "false") boolean revealFullPhone) {
        return Result.ok(registrationService.listByActivityForAdmin(activityId, revealFullPhone));
    }
}