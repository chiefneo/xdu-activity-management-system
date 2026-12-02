package com.xdu.activity.entity;

import com.xdu.activity.common.IdGenerator;

import java.time.LocalDateTime;

public class Registration {

    private Long id;
    private Long activityId;
    private String name;
    private String phone;
    private Long collegeId;
    private LocalDateTime registeredAt;

    /** 非表字段：管理端关联查询时填充 */
    private String collegeName;
    private LocalDateTime checkedAt;
    private String checkinMethod;

    public String maskedPhone() {
        return IdGenerator.maskPhone(this.phone);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Long getCollegeId() { return collegeId; }
    public void setCollegeId(Long collegeId) { this.collegeId = collegeId; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }

    public String getCollegeName() { return collegeName; }
    public void setCollegeName(String collegeName) { this.collegeName = collegeName; }

    public LocalDateTime getCheckedAt() { return checkedAt; }
    public void setCheckedAt(LocalDateTime checkedAt) { this.checkedAt = checkedAt; }

    public String getCheckinMethod() { return checkinMethod; }
    public void setCheckinMethod(String checkinMethod) { this.checkinMethod = checkinMethod; }
}