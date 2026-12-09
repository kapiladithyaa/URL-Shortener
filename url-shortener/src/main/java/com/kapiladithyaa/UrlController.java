package com.kapiladithyaa;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
public class UrlController {

    private final UrlStore store;

    public UrlController(UrlStore store) {
        this.store = store;
    }

    @PostMapping("/shorten")
    public ResponseEntity<ShortenResponse> shorten(
            @RequestBody ShortenRequest request) {

        String code = store.shorten(
                request.url(),
                request.customAlias(),
                request.expiresInDays());

        String shortUrl = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/{code}")
                .buildAndExpand(code)
                .toUriString();

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ShortenResponse(code, shortUrl));
    }

    @GetMapping("/{code:[a-zA-Z0-9_-]+}")
    public ResponseEntity<Void> redirect(
            @PathVariable("code") String code) {

        String url = store.resolve(code);

        return ResponseEntity
                .status(HttpStatus.FOUND)
                .location(URI.create(url))
                .build();
    }

    @GetMapping("/stats/{code}")
    public StatsResponse stats(
            @PathVariable("code") String code) {

        return store.getStats(code);
    }

    @GetMapping("/cache/stats")
    public Map<String, Object> cacheStats() {

        return store.cacheStats();
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> dashboardSummary() {

        return store.summary();
    }

    @GetMapping("/dashboard/links")
    public List<LinkSummary> dashboardLinks() {

        return store.recentLinks();
    }

    @GetMapping("/dashboard/top")
    public List<LinkSummary> dashboardTop() {

        return store.topLinks();
    }
}