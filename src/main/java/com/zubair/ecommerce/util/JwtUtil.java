package com.zubair.ecommerce.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import io.jsonwebtoken.Claims;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    private final SecretKey signingKey;
    private final long accessTokenMinutes;
    private final long refreshTokenHours;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-minutes}") long accessTokenMinutes,
            @Value("${app.jwt.refresh-token-hours}") long refreshTokenHours) {

        this.signingKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );
        this.accessTokenMinutes = accessTokenMinutes;
        this.refreshTokenHours = refreshTokenHours;
    }

//    create JWT access token
    public String generateAccessToken(
            UUID userId,
            String email,
            String role) {

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(email)
                .id(UUID.randomUUID().toString())
                .claim("userId", userId.toString())
                .claim("role", role)
                .claim("purpose", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(
                        now.plus(accessTokenMinutes, ChronoUnit.MINUTES)
                ))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /* Claims is an interface provided by JJWT that represents the information stored inside a JWT payload. */
    public Claims parseAccessToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .require("purpose", "access")
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String generateRefreshToken(UUID userId, String email) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(email)
                .id(UUID.randomUUID().toString())
                .claim("userId", userId.toString())
                .claim("purpose", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(
                        now.plus(refreshTokenHours, ChronoUnit.HOURS)
                ))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseRefreshToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .require("purpose", "refresh")
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}