package com.kapiladithyaa;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SlidingWindowRateLimiterTest {

    @Test
    void allowsUpToLimitThenBlocks() {

        SlidingWindowRateLimiter limiter =
                new SlidingWindowRateLimiter(2, 60);

        assertEquals(0, limiter.tryAcquire("1.1.1.1"));
        assertEquals(0, limiter.tryAcquire("1.1.1.1"));

        assertTrue(
                limiter.tryAcquire("1.1.1.1") > 0
        );
    }

    @Test
    void differentIpsAreIndependent() {

        SlidingWindowRateLimiter limiter =
                new SlidingWindowRateLimiter(1, 60);

        assertEquals(
                0,
                limiter.tryAcquire("1.1.1.1")
        );

        assertEquals(
                0,
                limiter.tryAcquire("2.2.2.2")
        );
    }

    @Test
    void allowsAgainAfterWindowPasses() throws Exception {

        SlidingWindowRateLimiter limiter =
                new SlidingWindowRateLimiter(1, 1);

        assertEquals(
                0,
                limiter.tryAcquire("1.1.1.1")
        );

        assertTrue(
                limiter.tryAcquire("1.1.1.1") > 0
        );

        Thread.sleep(1100);

        assertEquals(
                0,
                limiter.tryAcquire("1.1.1.1")
        );
    }
}