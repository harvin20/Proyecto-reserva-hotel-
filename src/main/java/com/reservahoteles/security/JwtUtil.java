package com.reservahoteles.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtUtil {
    private final SecretKey key;
    private final long expirationSeconds;

    public JwtUtil(@Value("${app.security.jwt.secret}") String base64Secret,
                   @Value("${app.security.jwt.expiration-seconds:3600}") long expirationSeconds) {
        byte[] bytes = Decoders.BASE64.decode(base64Secret);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET debe contener al menos 32 bytes aleatorios codificados en Base64");
        }
        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("La duracion del token debe ser positiva");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expirationSeconds = expirationSeconds;
    }

    public String generateToken(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("El usuario es obligatorio");
        }
        Instant now = Instant.now();
        return Jwts.builder()
            .issuer("reserva-hoteles-api")
            .subject(username)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(expirationSeconds)))
            .signWith(key, Jwts.SIG.HS256)
            .compact();
    }

    public String extractUsername(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(key)
            .requireIssuer("reserva-hoteles-api")
            .build()
            .parseSignedClaims(token)
            .getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new JwtException("Token sin datos de autenticacion");
        }
        return claims.getSubject();
    }

    public long getExpirationSeconds() { return expirationSeconds; }
}
