package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.AccessToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface AccessTokenRepository extends JpaRepository<AccessToken, UUID> {

    boolean existsByJtiAndUser_IdAndExpiresAtAfter(String jti, UUID userId, Instant now);
    void deleteByJtiAndUser_Id(String jti, UUID userId);
    void deleteByUser_Id(UUID userId);
}
