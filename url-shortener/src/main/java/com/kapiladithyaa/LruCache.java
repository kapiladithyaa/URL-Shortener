package com.kapiladithyaa;

import java.util.LinkedHashMap;
import java.util.Map;

public class LruCache<K, V> {

    private final LinkedHashMap<K, V> map;
    private long hits = 0;
    private long misses = 0;

    public LruCache(int maxEntries) {

        // true = access order
        // Every get() moves the entry to the most-recent end.
        this.map = new LinkedHashMap<>(16, 0.75f, true) {

            @Override
            protected boolean removeEldestEntry(
                    Map.Entry<K, V> eldest) {

                return size() > maxEntries;
            }
        };
    }

    public synchronized V get(K key) {

        V value = map.get(key);

        if (value == null) {
            misses++;
        } else {
            hits++;
        }

        return value;
    }

    public synchronized void put(K key, V value) {
        map.put(key, value);
    }

    public synchronized void clear() {
        map.clear();
        hits = 0;
        misses = 0;
    }

    public synchronized int size() {
        return map.size();
    }

    public synchronized long getHits() {
        return hits;
    }

    public synchronized long getMisses() {
        return misses;
    }
}