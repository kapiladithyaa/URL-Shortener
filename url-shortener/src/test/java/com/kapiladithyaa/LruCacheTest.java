package com.kapiladithyaa;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LruCacheTest {

    @Test
    void evictsLeastRecentlyUsed() {

        LruCache<String, String> cache =
                new LruCache<>(2);

        cache.put("a", "1");
        cache.put("b", "2");

        cache.get("a");

        cache.put("c", "3");

        assertNotNull(cache.get("a"));
        assertNull(cache.get("b"));
        assertNotNull(cache.get("c"));
    }

    @Test
    void countsHitsAndMisses() {

        LruCache<String, String> cache =
                new LruCache<>(2);

        cache.put("a", "1");

        cache.get("a");
        cache.get("x");

        assertEquals(1, cache.getHits());
        assertEquals(1, cache.getMisses());
    }
}