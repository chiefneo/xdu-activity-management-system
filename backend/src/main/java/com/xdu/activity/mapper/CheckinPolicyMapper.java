package com.xdu.activity.mapper;

import com.xdu.activity.entity.CheckinPolicy;
import org.apache.ibatis.annotations.Param;

public interface CheckinPolicyMapper {

    CheckinPolicy findByActivityId(@Param("activityId") Long activityId);

    int upsert(CheckinPolicy policy);
}
