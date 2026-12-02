package com.kapiladithyaa;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    Optional<UrlMapping> findByCode(String code);

    Optional<UrlMapping> findFirstByLongUrlAndExpiresAtIsNull(String longUrl);

    List<UrlMapping> findTop50ByOrderByCreatedAtDesc();

    List<UrlMapping> findTop5ByOrderByClickCountDesc();

    @Query("""
        SELECT COUNT(u)
        FROM UrlMapping u
        WHERE u.expiresAt IS NULL OR u.expiresAt > :now
    """)
    long countActive(@Param("now") Instant now);

    @Query("""
        SELECT COALESCE(SUM(u.clickCount), 0)
        FROM UrlMapping u
    """)
    long totalClicks();

    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE UrlMapping u
        SET u.clickCount = u.clickCount + 1
        WHERE u.code = :code
    """)
    int incrementClicks(@Param("code") String code);
}