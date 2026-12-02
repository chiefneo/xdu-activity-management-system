package com.xdu.activity.mapper;

import com.xdu.activity.entity.Attachment;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface AttachmentMapper {

    int insert(Attachment attachment);

    Attachment findById(@Param("id") Long id);

    List<Attachment> listByActivityId(@Param("activityId") Long activityId);

    int deleteByIdAndActivityId(@Param("id") Long id, @Param("activityId") Long activityId);
}