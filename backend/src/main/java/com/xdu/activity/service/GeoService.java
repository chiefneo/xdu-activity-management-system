package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.entity.CheckinPolicy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * WGS84 坐标围栏距离与精度核验组件。
 */
@Service
public class GeoService {

    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final long MAX_CAPTURE_SKEW_SECONDS = 30L;

    public BigDecimal verifyAndComputeDistance(CheckinPolicy policy,
                                               BigDecimal lat,
                                               BigDecimal lng,
                                               BigDecimal accuracyM,
                                               OffsetDateTime capturedAt,
                                               Instant serverNow) {
        if (lat == null || lng == null || accuracyM == null || capturedAt == null) {
            throw new BusinessException(ErrorCode.INVALID_GEO_LOCATION, "缺少手机定位坐标或采集时间，请授权定位后重试");
        }
        double uLat = lat.doubleValue();
        double uLng = lng.doubleValue();
        if (uLat < -90.0 || uLat > 90.0 || uLng < -180.0 || uLng > 180.0) {
            throw new BusinessException(ErrorCode.INVALID_GEO_LOCATION, "上报经纬度超出合法范围");
        }

        long skew = Math.abs(Duration.between(capturedAt.toInstant(), serverNow).getSeconds());
        if (skew > MAX_CAPTURE_SKEW_SECONDS) {
            throw new BusinessException(
                    ErrorCode.INVALID_GEO_LOCATION,
                    "定位采集时间与服务器时间偏差超过 30 秒，请重新获取定位后再签到",
                    Map.of("skewSeconds", skew)
            );
        }

        double acc = accuracyM.doubleValue();
        if (acc < 0.0 || acc > policy.getMaxAccuracyM()) {
            throw new BusinessException(
                    ErrorCode.INVALID_GEO_LOCATION,
                    "当前定位精度不足（" + accuracyM + "米，要求不大于" + policy.getMaxAccuracyM() + "米），请靠近窗边或重新定位",
                    Map.of("accuracyM", accuracyM, "maxAccuracyM", policy.getMaxAccuracyM())
            );
        }

        double meters = sphericalDistanceMeters(
                policy.getCenterLat().doubleValue(),
                policy.getCenterLng().doubleValue(),
                uLat,
                uLng
        );
        BigDecimal rounded = BigDecimal.valueOf(meters).setScale(2, RoundingMode.HALF_UP);
        if (meters > policy.getRadiusM()) {
            throw new BusinessException(
                    ErrorCode.INVALID_GEO_LOCATION,
                    "当前位置距会场 " + rounded + " 米，超出允许签到半径 " + policy.getRadiusM() + " 米",
                    Map.of("distanceM", rounded, "radiusM", policy.getRadiusM())
            );
        }
        return rounded;
    }

    public double sphericalDistanceMeters(double latA, double lngA, double latB, double lngB) {
        double phi1 = Math.toRadians(latA);
        double phi2 = Math.toRadians(latB);
        double halfDLat = Math.sin(Math.toRadians(latB - latA) * 0.5);
        double halfDLng = Math.sin(Math.toRadians(lngB - lngA) * 0.5);
        double chordSq = halfDLat * halfDLat + Math.cos(phi1) * Math.cos(phi2) * halfDLng * halfDLng;
        double angularDist = 2.0 * Math.asin(Math.min(1.0, Math.sqrt(chordSq)));
        return EARTH_RADIUS_METERS * angularDist;
    }
}
