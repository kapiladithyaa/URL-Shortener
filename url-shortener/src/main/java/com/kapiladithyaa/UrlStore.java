package com.kapiladithyaa;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UrlStore {

    private final UrlMappingRepository repository;
    private final LruCache<String, CachedLink> cache;

    private static final Pattern ALIAS_PATTERN =
            Pattern.compile("^[a-zA-Z0-9_-]{3,30}$");

    private static final Set<String> RESERVED =
            Set.of(
                    "stats",
                    "shorten",
                    "h2-console",
                    "error",
                    "favicon",
                    "cache",
                    "dashboard",
                    "index.html"
            );

    public UrlStore(
            UrlMappingRepository repository,
            @Value("${cache.capacity:1000}") int cacheCapacity) {

        this.repository = repository;
        this.cache = new LruCache<>(cacheCapacity);
    }

    @Transactional
    public String shorten(String longUrl) {
        return shorten(longUrl, null, null);
    }

    @Transactional
    public String shorten(
            String longUrl,
            String alias,
            Integer expiresInDays) {

        if (!isValidUrl(longUrl)) {
            throw new IllegalArgumentException(
                    "Invalid URL: " + longUrl
            );
        }

        if (expiresInDays != null
                && (expiresInDays < 1 || expiresInDays > 365)) {

            throw new IllegalArgumentException(
                    "expiresInDays must be between 1 and 365"
            );
        }

        boolean hasAlias =
                alias != null && !alias.isBlank();

        if (hasAlias) {

            validateAlias(alias);

            if (repository.findByCode(alias).isPresent()) {
                throw new AliasTakenException(alias);
            }

        } else if (expiresInDays == null) {

            Optional<UrlMapping> existing =
                    repository.findFirstByLongUrlAndExpiresAtIsNull(longUrl);

            if (existing.isPresent()) {
                return existing.get().getCode();
            }
        }

        UrlMapping mapping = new UrlMapping(longUrl);

        if (expiresInDays != null) {
            mapping.setExpiresAt(
                    Instant.now().plus(
                            expiresInDays,
                            ChronoUnit.DAYS
                    )
            );
        }

        if (hasAlias) {

            mapping.setCode(alias);
            repository.save(mapping);

            return alias;
        }

        repository.save(mapping);

        mapping.setCode(
                Base62.encode(mapping.getId())
        );

        return mapping.getCode();
    }

    private void validateAlias(String alias) {

        if (!ALIAS_PATTERN.matcher(alias).matches()) {

            throw new IllegalArgumentException(
                    "Alias must be 3-30 characters: letters, digits, '-' or '_'"
            );
        }

        if (RESERVED.contains(alias.toLowerCase())) {

            throw new IllegalArgumentException(
                    "Alias is reserved: " + alias
            );
        }
    }

    @Transactional
    public String resolve(String code) {

        // 1. Check cache first
        CachedLink cached = cache.get(code);

        if (cached != null) {

            // 2. Check whether cached link has expired
            if (isExpired(cached.expiresAt())) {
                throw new LinkExpiredException(code);
            }

            // 3. Update click count in database
            repository.incrementClicks(code);

            // 4. Return URL directly from cache
            return cached.longUrl();
        }

        // 5. Cache miss → search database
        UrlMapping mapping = repository.findByCode(code)
                .orElseThrow(
                        () -> new CodeNotFoundException(code)
                );

        // 6. Check whether database link has expired
        if (isExpired(mapping.getExpiresAt())) {
            throw new LinkExpiredException(code);
        }

        // 7. Store URL in cache
        cache.put(
                code,
                new CachedLink(
                        mapping.getLongUrl(),
                        mapping.getExpiresAt()
                )
        );

        // 8. Update click count
        repository.incrementClicks(code);

        // 9. Return URL
        return mapping.getLongUrl();
    }

    private boolean isExpired(Instant expiresAt) {

        return expiresAt != null
                && expiresAt.isBefore(Instant.now());
    }

    public Map<String, Object> cacheStats() {

        return Map.of(
                "size", cache.size(),
                "hits", cache.getHits(),
                "misses", cache.getMisses()
        );
    }

    public void clearCache() {

        cache.clear();
    }

    @Transactional(readOnly = true)
    public StatsResponse getStats(String code) {

        UrlMapping mapping = repository.findByCode(code)
                .orElseThrow(
                        () -> new CodeNotFoundException(code)
                );

        return new StatsResponse(
                mapping.getCode(),
                mapping.getLongUrl(),
                mapping.getCreatedAt(),
                mapping.getExpiresAt(),
                mapping.getClickCount()
        );
    }

    @Transactional(readOnly = true)
    public List<LinkSummary> recentLinks() {

        return repository
                .findTop50ByOrderByCreatedAtDesc()
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LinkSummary> topLinks() {

        return repository
                .findTop5ByOrderByClickCountDesc()
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary() {

        Map<String, Object> m =
                new LinkedHashMap<>();

        m.put("totalLinks", repository.count());

        m.put(
                "activeLinks",
                repository.countActive(Instant.now())
        );

        m.put(
                "totalClicks",
                repository.totalClicks()
        );

        m.put("cache", cacheStats());

        return m;
    }

    private LinkSummary toSummary(UrlMapping m) {

        return new LinkSummary(
                m.getCode(),
                m.getLongUrl(),
                m.getCreatedAt(),
                m.getExpiresAt(),
                m.getClickCount()
        );
    }

    private boolean isValidUrl(String url) {

        try {

            URI uri = new URI(url);
            String scheme = uri.getScheme();

            return uri.getHost() != null
                    && ("http".equals(scheme)
                    || "https".equals(scheme));

        } catch (Exception e) {

            return false;
        }
    }
}