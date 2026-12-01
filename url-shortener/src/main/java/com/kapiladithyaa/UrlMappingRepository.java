package com.kapiladithyaa;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    Optional<UrlMapping> findByCode(String code);

    Optional<UrlMapping> findFirstByLongUrlAndExpiresAtIsNull(String longUrl);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.code = :code")
    int incrementClicks(@Param("code") String code);
}