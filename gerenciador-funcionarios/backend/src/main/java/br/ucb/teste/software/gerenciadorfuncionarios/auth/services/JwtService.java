package br.ucb.teste.software.gerenciadorfuncionarios.auth.services;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@Service
public class JwtService {
    public static final Duration LIFETIME = Duration.ofMinutes(30);
    private static final String ISSUER = "ucb-staff";
    private final SecretKey key;

    public JwtService(@Value("${app.jwt-secret}") String secret) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("JWT_SECRET must be Base64");
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET requires at least 32 random bytes");
        }
        key = Keys.hmacShaKeyFor(bytes);
    }

    public String issue(String username) {
        Instant now = Instant.now();
        return Jwts.builder().issuer(ISSUER).subject(username).issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(LIFETIME))).signWith(key).compact();
    }

    public String subject(String token) {
        var claims = Jwts.parser().verifyWith(key).requireIssuer(ISSUER).build()
                .parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null) {
            throw new IllegalArgumentException("Incomplete session");
        }
        return claims.getSubject();
    }
}
