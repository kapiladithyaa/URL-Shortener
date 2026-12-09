package com.kapiladithyaa;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@SpringBootTest
@Transactional
class UrlStoreTest {

    @Autowired
    private UrlStore store;

    @Autowired
    private UrlMappingRepository repository;

    @BeforeEach
    void clearCache() {
        store.clearCache();
    }

    @Test
    void shortenReturnsCode() {
        String code = store.shorten("https://www.google.com");

        assertNotNull(code);
        assertEquals(
                "https://www.google.com",
                store.resolve(code));
    }

    @Test
    void sameUrlGivesSameCode() {
        String first = store.shorten("https://www.google.com");
        String second = store.shorten("https://www.google.com");

        assertEquals(first, second);
    }

    @Test
    void differentUrlsGiveDifferentCodes() {
        String a = store.shorten("https://www.google.com");
        String b = store.shorten("https://github.com");

        assertNotEquals(a, b);
    }

    @Test
    void resolveReturnsOriginalUrl() {
        String code = store.shorten("https://github.com");

        assertEquals(
                "https://github.com",
                store.resolve(code));
    }

    @Test
    void resolveUnknownCodeThrows() {
        assertThrows(
                CodeNotFoundException.class,
                () -> store.resolve("zzz"));
    }

    @Test
    void invalidUrlThrows() {
        assertThrows(
                IllegalArgumentException.class,
                () -> store.shorten("hello"));

        assertThrows(
                IllegalArgumentException.class,
                () -> store.shorten("ftp://example.com"));
    }

    @Test
    void secondResolveIsCacheHit() {

        String code = store.shorten("https://cache-test.example.com");

        store.resolve(code);
        store.resolve(code);

        assertEquals(
                1L,
                store.cacheStats().get("hits"));

        assertEquals(
                1L,
                store.cacheStats().get("misses"));
    }

    @Test
    void expiredLinkThrowsException() {

        String code = store.shorten(
                "https://example.com",
                null,
                1);

        UrlMapping mapping = repository.findByCode(code)
                .orElseThrow();

        // Set expiry time to the past
        mapping.setExpiresAt(Instant.now().minusSeconds(60));

        repository.saveAndFlush(mapping);

        // Remove cached data to force a database lookup
        store.clearCache();

        assertThrows(
                LinkExpiredException.class,
                () -> store.resolve(code));
    }
}