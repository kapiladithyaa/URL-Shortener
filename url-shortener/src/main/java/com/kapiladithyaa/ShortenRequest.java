package com.kapiladithyaa;

public record ShortenRequest(
        String url,
        String customAlias,
        Integer expiresInDays
) {}