package bank.payday.authservice.service;

import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.function.Function;

import org.springframework.core.env.Environment;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final Key signKey;
    private final long expirationMs;

    public JwtService(Environment env) {
        // Önce application.properties -> sonra ENV -> sonra eski isim
        String base64Secret = firstNonBlank(
                env.getProperty("jwt.secret"),
                env.getProperty("APP_JWT_SECRET"),
                env.getProperty("app.jwt.secret")
        );

        if (base64Secret == null || base64Secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret bulunamadı. 'application.properties' içine jwt.secret koyun " +
                            "veya ortam değişkeni APP_JWT_SECRET ayarlayın."
            );
        }

        this.signKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));

        String expProp = env.getProperty("jwt.expirationMinutes", "60");
        long minutes;
        try {
            minutes = Long.parseLong(expProp.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("jwt.expirationMinutes sayısal olmalı. Mevcut: " + expProp);
        }
        this.expirationMs = minutes * 60_000L;
    }

    private static String firstNonBlank(String... vals) {
        for (String v : vals) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    public String generateToken(String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public boolean isTokenValid(String token, UserDetails user) {
        final String username = extractUsername(token);
        return username.equals(user.getUsername()) && !isExpired(token);
    }

    private boolean isExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(signKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
        return resolver.apply(claims);
    }
}