package com.xdu.activity.mapper;

import com.xdu.activity.entity.CheckinToken;
import org.apache.ibatis.annotations.Param;

public interface CheckinTokenMapper {

    int insert(CheckinToken token);

    CheckinToken findByTokenHash(@Param("tokenHash") String tokenHash);

    int revokeAllByActivityId(@Param("activityId") Long activityId);
}
