package com.xdu.activity.mapper;

import com.xdu.activity.entity.Poster;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PosterMapper {

    int insert(Poster poster);

    Poster findByPublicCode(@Param("publicCode") String publicCode);

    Poster findLatestActiveByActivityId(@Param("activityId") Long activityId);

    List<Poster> listByActivityId(@Param("activityId") Long activityId);

    int revokeAllByActivityId(@Param("activityId") Long activityId);
}