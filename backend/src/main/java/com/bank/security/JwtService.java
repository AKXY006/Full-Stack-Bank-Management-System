package com.bank.security;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import com.bank.config.JwtProperties;
import com.bank.entity.AppUser;
import com.bank.entity.Role;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        byte[] keyBytes = Decoders.BASE64.decode(properties.secret());
        if (keyBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret must decode to at least 256 bits");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public IssuedToken createAccessToken(AppUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(properties.accessTokenSeconds());
        String token = Jwts.builder()
                .issuer(properties.issuer())
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .claim("tv", user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .id(UUID.randomUUID().toString())
                .signWith(signingKey)
                .compact();
        return new IssuedToken(token, expiresAt, properties.accessTokenSeconds());
    }

    public ParsedToken parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new ParsedToken(
                claims.getSubject(),
                ((Number) claims.get("uid")).longValue(),
                Role.valueOf(claims.get("role", String.class)),
                ((Number) claims.get("tv")).intValue(),
                claims.getExpiration().toInstant()
        );
    }

    public long accessTokenSeconds() {
        return properties.accessTokenSeconds();
    }

    public record IssuedToken(String value, Instant expiresAt, long expiresInSeconds) {
    }

    public record ParsedToken(
            String email,
            Long userId,
            Role role,
            int tokenVersion,
            Instant expiresAt
    ) {
    }
}
