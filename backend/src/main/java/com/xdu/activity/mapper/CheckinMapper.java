package com.xdu.activity.mapper;

import com.xdu.activity.entity.Checkin;
import org.apache.ibatis.annotations.Param;

public interface CheckinMapper {

    int insert(Checkin checkin);

    Checkin findByRegistrationId(@Param("registrationId") Long registrationId);

    int countByActivityId(@Param("activityId") Long activityId);
}
