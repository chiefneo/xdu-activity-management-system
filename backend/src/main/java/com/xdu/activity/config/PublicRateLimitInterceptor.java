package com.xdu.activity.config;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 公开接口基础限流拦截器（按客户端 IP + 路径每分钟固定窗口计数）。
 */
@Component
public class PublicRateLimitInterceptor implements HandlerInterceptor {

    private static final long WINDOW_MS = 60_000L;

    private final AppProperties appProperties;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public PublicRateLimitInterceptor(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        int limit = Math.max(10, appProperties.getRateLimit().getPublicRequestsPerMinute());
        String key = resolveClientIp(request) + ":" + request.getRequestURI();
        long now = System.currentTimeMillis();

        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStart >= WINDOW_MS) {
                return new WindowCounter(now);
            }
            return existing;
        });

        if (counter.count.incrementAndGet() > limit) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "操作过于频繁，请 1 分钟后再试");
        }
        // Lightweight cleanup when map grows large
        if (counters.size() > 5000) {
            counters.entrySet().removeIf(e -> now - e.getValue().windowStart >= WINDOW_MS);
        }
        return true;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static final class WindowCounter {
        final long windowStart;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}
