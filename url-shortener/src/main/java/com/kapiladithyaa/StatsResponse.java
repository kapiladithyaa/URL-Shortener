package com.kapiladithyaa;

import java.time.Instant;

public record StatsResponse(
        String code,
        String longUrl,
        Instant createdAt,
        Instant expiresAt,
        long clickCount
) {}