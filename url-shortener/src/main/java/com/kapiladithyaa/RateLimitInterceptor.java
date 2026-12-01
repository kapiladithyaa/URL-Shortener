package com.kapiladithyaa;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final SlidingWindowRateLimiter limiter;

    public RateLimitInterceptor(SlidingWindowRateLimiter limiter) {
        this.limiter = limiter;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws Exception {

        long waitMillis = limiter.tryAcquire(request.getRemoteAddr());

        if (waitMillis == 0) {
            return true;
        }

        long retryAfterSeconds = (waitMillis + 999) / 1000;

        response.setStatus(429);
        response.setHeader(
                "Retry-After",
                String.valueOf(retryAfterSeconds));
        response.setContentType("application/json");

        response.getWriter().write(
                "{\"error\":\"Too many requests. Try again in "
                        + retryAfterSeconds
                        + " seconds.\"}");

        return false;
    }
}