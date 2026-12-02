package com.xdu.activity.mapper;

import com.xdu.activity.entity.Registration;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface RegistrationMapper {

    int insert(Registration registration);

    int countByActivityId(@Param("activityId") Long activityId);

    Registration findByActivityIdAndPhone(@Param("activityId") Long activityId,
                                          @Param("phone") String phone);

    List<Registration> listByActivityId(@Param("activityId") Long activityId);
}