package com.kapiladithyaa;

import java.time.Instant;

public record CachedLink(String longUrl, Instant expiresAt) {}