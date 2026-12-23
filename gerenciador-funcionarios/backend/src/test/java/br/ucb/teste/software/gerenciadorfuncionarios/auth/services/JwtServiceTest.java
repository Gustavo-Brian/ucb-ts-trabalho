package br.ucb.teste.software.gerenciadorfuncionarios.auth.services;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private final javax.crypto.SecretKey key = Jwts.SIG.HS256.key().build();
    private final JwtService service = new JwtService(Base64.getEncoder().encodeToString(key.getEncoded()));

    @Test
    void readsIssuedSubject() {
        assertEquals("synthetic", service.subject(service.issue("synthetic")));
    }

    @Test
    void rejectsExpiredSession() {
        var expired = Jwts.builder().issuer("ucb-staff").subject("synthetic")
                .expiration(new Date(1000)).signWith(key).compact();
        assertThrows(ExpiredJwtException.class, () -> service.subject(expired));
    }

    @Test
    void rejectsUnexpectedIssuer() {
        var other = Jwts.builder().issuer("other").subject("synthetic")
                .expiration(new Date(System.currentTimeMillis() + 60000)).signWith(key).compact();
        assertThrows(JwtException.class, () -> service.subject(other));
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalStateException.class, () -> new JwtService(""));
        assertThrows(IllegalStateException.class, () -> new JwtService(UUID.randomUUID().toString()));
    }
}
