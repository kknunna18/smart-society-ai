package com.example.smartsocietyai.auth.service;

import com.example.smartsocietyai.auth.entity.UserAccount;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final SecretKey KEY = Keys.hmacShaKeyFor(new byte[64]);
    private JwtService service;

    @BeforeEach
    void setUp() {
        service = new JwtService(Encoders.BASE64.encode(KEY.getEncoded()), 300_000L);
    }

    @Test
    void generatesAndValidatesTokenForPersistedUser() {
        UserAccount user = new UserAccount();
        user.setId(101L);
        user.setEmail("resident@example.com");

        String token = service.generateToken(user);

        assertEquals("resident@example.com", service.extractEmail(token));
        assertTrue(service.isTokenValid(token, "resident@example.com"));
        assertFalse(service.isTokenValid(token, "other@example.com"));
    }

    @Test
    void refusesToGenerateTokenForUnpersistedUser() {
        UserAccount user = new UserAccount();
        user.setEmail("resident@example.com");

        assertThrows(IllegalArgumentException.class, () -> service.generateToken(user));
    }

    @Test
    void rejectsTokenMissingUserIdClaim() {
        String token = Jwts.builder().subject("resident@example.com")
                .issuedAt(new Date(System.currentTimeMillis() - 1_000))
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(KEY).compact();

        assertFalse(service.isTokenValid(token, "resident@example.com"));
    }

    @Test
    void rejectsTokenMissingExpiration() {
        String token = Jwts.builder().subject("resident@example.com").claim("userId", 101L)
                .issuedAt(new Date(System.currentTimeMillis() - 1_000))
                .signWith(KEY).compact();

        assertThrows(RuntimeException.class, () -> service.isTokenValid(token, "resident@example.com"));
    }

    @Test
    void rejectsExpiredToken() {
        String token = Jwts.builder().subject("resident@example.com").claim("userId", 101L)
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(KEY).compact();

        assertThrows(RuntimeException.class, () -> service.isTokenValid(token, "resident@example.com"));
    }
}
