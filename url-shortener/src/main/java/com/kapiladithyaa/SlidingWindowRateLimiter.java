package com.kapiladithyaa;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SlidingWindowRateLimiter {

    private final int maxRequests;
    private final long windowMillis;
    private final Map<String, Deque<Long>> requests = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(
            @Value("${ratelimit.shorten.max:10}") int maxRequests,
            @Value("${ratelimit.shorten.window-seconds:60}") long windowSeconds) {

        this.maxRequests = maxRequests;
        this.windowMillis = windowSeconds * 1000;
    }

    /** Returns 0 if allowed, otherwise the milliseconds to wait before retrying. */
    public long tryAcquire(String key) {

        long now = System.currentTimeMillis();

        Deque<Long> timestamps =
                requests.computeIfAbsent(key, k -> new ArrayDeque<>());

        synchronized (timestamps) {

            purgeOld(timestamps, now);

            if (timestamps.size() >= maxRequests) {

                return windowMillis
                        - (now - timestamps.peekFirst());
            }

            timestamps.addLast(now);

            return 0;
        }
    }

    private void purgeOld(Deque<Long> timestamps, long now) {

        while (!timestamps.isEmpty()
                && now - timestamps.peekFirst() >= windowMillis) {

            timestamps.pollFirst();
        }
    }

    /** Removes IPs with no recent requests so the map doesn't grow forever. */
    @Scheduled(fixedDelay = 60_000)
    public void cleanup() {

        long now = System.currentTimeMillis();

        requests.entrySet().removeIf(entry -> {

            synchronized (entry.getValue()) {

                purgeOld(entry.getValue(), now);

                return entry.getValue().isEmpty();
            }
        });
    }
}