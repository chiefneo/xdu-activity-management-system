package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.entity.Activity;
import com.xdu.activity.entity.ActivityStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActivityServiceRulesTest {

    @Test
    void computesFourStatusesByPriority() {
        Activity a = new Activity();
        a.setRegistrationStart(LocalDateTime.of(2026, 4, 1, 9, 0));
        a.setRegistrationDeadline(LocalDateTime.of(2026, 4, 10, 12, 0));
        a.setStartTime(LocalDateTime.of(2026, 4, 10, 14, 0));
        a.setEndTime(LocalDateTime.of(2026, 4, 10, 17, 0));

        // 1. 未发布
        assertEquals(ActivityStatus.UNPUBLISHED, a.computeStatus(LocalDateTime.of(2026, 4, 5, 10, 0)));

        // 2. 已发布但未到报名开始 -> 报名中 + notOpenYet=true
        a.setPublishedAt(LocalDateTime.of(2026, 3, 25, 10, 0));
        assertEquals(ActivityStatus.REGISTERING, a.computeStatus(LocalDateTime.of(2026, 3, 30, 10, 0)));
        assertTrue(a.isNotOpenYet(LocalDateTime.of(2026, 3, 30, 10, 0)));

        // 3. 报名区间内
        assertEquals(ActivityStatus.REGISTERING, a.computeStatus(LocalDateTime.of(2026, 4, 5, 10, 0)));
        assertFalse(a.isNotOpenYet(LocalDateTime.of(2026, 4, 5, 10, 0)));

        // 4. 到达报名截止时刻（左闭右开） -> 已截止
        assertEquals(ActivityStatus.CLOSED, a.computeStatus(LocalDateTime.of(2026, 4, 10, 12, 0)));

        // 5. 到达活动结束时刻 -> 已结束
        assertEquals(ActivityStatus.ENDED, a.computeStatus(LocalDateTime.of(2026, 4, 10, 17, 0)));
    }

    @Test
    void rejectsInvalidTimeOrderAndHttpLiveUrl() {
        LocalDateTime t1 = LocalDateTime.of(2026, 4, 1, 9, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 4, 10, 12, 0);
        LocalDateTime t3 = LocalDateTime.of(2026, 4, 10, 14, 0);
        LocalDateTime t4 = LocalDateTime.of(2026, 4, 10, 17, 0);

        ActivityService.validateTimeOrder(t1, t2, t3, t4);

        BusinessException badTime = assertThrows(
                BusinessException.class,
                () -> ActivityService.validateTimeOrder(t1, t3, t2, t4)
        );
        assertEquals(ErrorCode.INVALID_TIME_RANGE, badTime.getErrorCode());

        assertNull(ActivityService.normalizeAndValidateLiveUrl("   "));
        assertEquals("https://live.xdu.edu.cn/room/1",
                ActivityService.normalizeAndValidateLiveUrl(" https://live.xdu.edu.cn/room/1 "));

        BusinessException badUrl = assertThrows(
                BusinessException.class,
                () -> ActivityService.normalizeAndValidateLiveUrl("http://insecure.example.com")
        );
        assertEquals(ErrorCode.BAD_REQUEST, badUrl.getErrorCode());
    }

    @Test
    void stripsXssTagsFromIntro() {
        String cleaned = ActivityService.sanitizeIntro("<b>欢迎</b><script>alert(1)</script>参加宣讲会");
        assertEquals("欢迎参加宣讲会", cleaned);
    }
}