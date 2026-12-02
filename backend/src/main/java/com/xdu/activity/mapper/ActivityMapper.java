package com.xdu.activity.mapper;

import com.xdu.activity.entity.Activity;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityMapper {

    int insert(Activity activity);

    Activity findById(@Param("id") Long id);

    /**
     * 事务内锁定目标活动行（SELECT ... FOR UPDATE），所有写事务统一先锁活动主行防死锁。
     */
    Activity lockByIdForUpdate(@Param("id") Long id);

    int countRegistrationsByActivityId(@Param("activityId") Long activityId);

    long countByFilter(@Param("type") String type,
                       @Param("status") String status,
                       @Param("startFrom") LocalDateTime startFrom,
                       @Param("startTo") LocalDateTime startTo,
                       @Param("keyword") String keyword,
                       @Param("now") LocalDateTime now);

    List<Activity> queryPageByFilter(@Param("type") String type,
                                     @Param("status") String status,
                                     @Param("startFrom") LocalDateTime startFrom,
                                     @Param("startTo") LocalDateTime startTo,
                                     @Param("keyword") String keyword,
                                     @Param("now") LocalDateTime now,
                                     @Param("limit") int limit,
                                     @Param("offset") int offset);

    /**
     * 带乐观锁 version 校验的任意状态编辑更新，成功返回 1，并发冲突返回 0。
     */
    int updateWithOptimisticLock(@Param("activity") Activity activity,
                                 @Param("expectedVersion") int expectedVersion);

    /**
     * 软删除活动（保留历史报名与签到供审计）。
     */
    int softDelete(@Param("id") Long id);

    /**
     * 软删除联动：立即撤销该活动的所有宣传页版本与动态签到令牌。
     */
    int revokePostersByActivityId(@Param("activityId") Long activityId);

    int revokeTokensByActivityId(@Param("activityId") Long activityId);
    int updatePublishedPoster(@Param("id") Long id,
                              @Param("posterVersion") int posterVersion,
                              @Param("now") LocalDateTime now);
}