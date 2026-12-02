package com.xdu.activity.common;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * 统一服务端正 BIGINT 主键生成、安全随机令牌、SHA-256 摘要与手机号脱敏工具。
 */
@Component
public class IdGenerator {

    private static final long EPOCH = 1735689600000L; // 2025-01-01T00:00:00Z
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private long lastTimestamp = -1L;
    private long sequence = 0L;

    /**
     * 生成全局递增的正 BIGINT 编号（单机 Snowflake 风格：41位毫秒差 + 12位序列）。
     */
    public synchronized long nextId() {
        long now = System.currentTimeMillis();
        if (now < lastTimestamp) {
            now = lastTimestamp;
        }
        if (now == lastTimestamp) {
            sequence = (sequence + 1) & 0xFFF;
            if (sequence == 0) {
                while (now <= lastTimestamp) {
                    now = System.currentTimeMillis();
                }
            }
        } else {
            sequence = 0L;
        }
        lastTimestamp = now;
        return ((now - EPOCH) << 12) | sequence;
    }

    /**
     * 生成不可猜测的随机标识（如 public_code、动态签到令牌原文）。
     */
    public String nextSecureCode(String prefix, int randomBytes) {
        byte[] buf = new byte[randomBytes];
        SECURE_RANDOM.nextBytes(buf);
        return prefix + HexFormat.of().formatHex(buf);
    }

    /**
     * 计算 SHA-256 十六进制摘要（64位小写，用于 t_checkin_token.token_hash）。
     */
    public String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    /**
     * 大陆 11 位手机号脱敏（13812345678 -> 138****5678）。
     */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "****";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
