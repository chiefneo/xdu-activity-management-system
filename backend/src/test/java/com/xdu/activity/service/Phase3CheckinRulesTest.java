package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.entity.CheckinMode;
import com.xdu.activity.entity.CheckinPolicy;
import com.xdu.activity.entity.CheckinToken;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class Phase3CheckinRulesTest {

    @Test
    void checksToken30sExpiryAndRevocation() {
        LocalDateTime issued = LocalDateTime.of(2026, 4, 18, 14, 0, 0);
        CheckinToken token = new CheckinToken();
        token.setIssuedAt(issued);
        token.setExpiresAt(issued.plusSeconds(30));
        token.setIsRevoked((short) 0);

        assertTrue(token.isValidAt(issued));
        assertTrue(token.isValidAt(issued.plusSeconds(29)));
        assertFalse(token.isValidAt(issued.plusSeconds(30)));

        token.setIsRevoked((short) 1);
        assertFalse(token.isValidAt(issued.plusSeconds(5)));
    }

    @Test
    void verifiesGeoFenceDistanceAccuracyAndFreshness() {
        GeoService geo = new GeoService();
        CheckinPolicy policy = new CheckinPolicy();
        policy.setMode(CheckinMode.BOTH);
        policy.setCenterLat(new BigDecimal("34.1235800"));
        policy.setCenterLng(new BigDecimal("108.8312400"));
        policy.setRadiusM(150);
        policy.setMaxAccuracyM(80);

        Instant now = Instant.parse("2026-04-18T06:16:00Z");
        OffsetDateTime fresh = OffsetDateTime.ofInstant(now.minusSeconds(3), ZoneOffset.ofHours(8));

        // 围栏内（约 30 米）通过
        BigDecimal dist = geo.verifyAndComputeDistance(
                policy,
                new BigDecimal("34.1238000"),
                new BigDecimal("108.8313500"),
                new BigDecimal("18.5"),
                fresh,
                now
        );
        assertTrue(dist.doubleValue() > 0 && dist.doubleValue() < 50);

        // 超围栏距离（约 500 米）拒绝
        BusinessException outOfRange = assertThrows(BusinessException.class, () ->
                geo.verifyAndComputeDistance(
                        policy,
                        new BigDecimal("34.1280000"),
                        new BigDecimal("108.8312400"),
                        new BigDecimal("15.0"),
                        fresh,
                        now
                ));
        assertEquals(ErrorCode.INVALID_GEO_LOCATION, outOfRange.getErrorCode());

        // 定位精度不足（120m > 80m）拒绝
        BusinessException lowAcc = assertThrows(BusinessException.class, () ->
                geo.verifyAndComputeDistance(
                        policy,
                        new BigDecimal("34.1236000"),
                        new BigDecimal("108.8312500"),
                        new BigDecimal("120.0"),
                        fresh,
                        now
                ));
        assertEquals(ErrorCode.INVALID_GEO_LOCATION, lowAcc.getErrorCode());

        // 伪造过时采集时间（超过 30s）拒绝
        OffsetDateTime stale = OffsetDateTime.ofInstant(now.minusSeconds(45), ZoneOffset.ofHours(8));
        BusinessException staleEx = assertThrows(BusinessException.class, () ->
                geo.verifyAndComputeDistance(
                        policy,
                        new BigDecimal("34.1236000"),
                        new BigDecimal("108.8312500"),
                        new BigDecimal("15.0"),
                        stale,
                        now
                ));
        assertEquals(ErrorCode.INVALID_GEO_LOCATION, staleEx.getErrorCode());
    }
}
