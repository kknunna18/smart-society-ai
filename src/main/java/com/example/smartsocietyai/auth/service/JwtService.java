package com.example.smartsocietyai.auth.service;

import com.example.smartsocietyai.auth.entity.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expiration;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration}") long expiration) {
        this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        if (expiration <= 0) {
            throw new IllegalArgumentException("JWT expiration must be positive.");
        }
        this.expiration = expiration;
    }

    public String generateToken(UserAccount user) {
        if (user == null || user.getId() == null || user.getId() <= 0
                || user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalArgumentException("A persisted user with an email is required to create a JWT.");
        }

        Date now = new Date();
        Date expiry = new Date(now.getTime() + expiration);
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    public String extractEmail(String token) {
        return getClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, String email) {
        Claims claims = getClaims(token);
        Object userIdClaim = claims.get("userId");
        Date issuedAt = claims.getIssuedAt();
        Date expiry = claims.getExpiration();

        return email != null
                && email.equals(claims.getSubject())
                && userIdClaim instanceof Number userId
                && userId.longValue() > 0
                && userId.doubleValue() == userId.longValue()
                && issuedAt != null
                && expiry != null
                && expiry.after(issuedAt)
                && !issuedAt.after(new Date(System.currentTimeMillis() + 60_000));
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .clockSkewSeconds(60)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
