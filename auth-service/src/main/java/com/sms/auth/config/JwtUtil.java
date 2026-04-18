package com.sms.auth.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms:86400000}")
    private long expirationMs;

    @Value("${jwt.refresh-expiration-ms:604800000}")
    private long refreshExpirationMs;

    // ── Access Token ─────────────────────────────────────────────────────
    public String generateAccessToken(String username, String role,
                                      Long schoolId, Long entityId) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .claim("schoolId", schoolId)
                .claim("entityId", entityId)
                .claim("type", "ACCESS")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getKey())
                .compact();
    }

    // ── Refresh Token ────────────────────────────────────────────────────
    public String generateRefreshToken(String username) {
        return Jwts.builder()
                .subject(username)
                .claim("type", "REFRESH")
                .claim("jti", UUID.randomUUID().toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpirationMs))
                .signWith(getKey())
                .compact();
    }

    public long getRefreshExpirationMs() { return refreshExpirationMs; }
    public long getExpirationMs()        { return expirationMs; }

    // ── Extract ──────────────────────────────────────────────────────────
    public String extractUsername(String token)  { return getClaims(token).getSubject(); }
    public String extractRole(String token)      { return getClaims(token).get("role", String.class); }
    public Long   extractSchoolId(String token)  { return getClaims(token).get("schoolId", Long.class); }
    public Long   extractEntityId(String token)  { return getClaims(token).get("entityId", Long.class); }

    public boolean isValid(String token) {
        try { getClaims(token); return true; }
        catch (Exception e) { log.warn("Invalid JWT: {}", e.getMessage()); return false; }
    }

    public Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
