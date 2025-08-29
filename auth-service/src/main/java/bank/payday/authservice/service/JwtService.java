package bank.payday.authservice.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

import org.springframework.security.core.userdetails.UserDetails;

/**
 * JJWT (0.11.x) ile HS256 imzalı JWT üretimi ve doğrulaması.
 */
public class JwtService {

    private final SecretKey jwtSigningKey;

    public JwtService(SecretKey jwtSigningKey) {
        this.jwtSigningKey = jwtSigningKey;
    }

    /** 1 saat geçerli token üretir (geriye dönük uyumluluk). */
    public String generate(String username) {
        return generate(username, null, 60 * 60);
    }

    /** userId claim'i ekleyerek 1 saat geçerli token üretir. */
    public String generate(String username, Long userId) {
        return generate(username, userId, 60 * 60);
    }

    /** userId claim'i ve özel TTL ile token üretir. */
    public String generate(String username, Long userId, long ttlSeconds) {
        Instant now = Instant.now();

        var builder = Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusSeconds(ttlSeconds)));

        if (userId != null) {
            builder.claim("userId", userId); // Gateway bu claim'den X-User-Id üretir
        }

        return builder.signWith(jwtSigningKey, SignatureAlgorithm.HS256).compact();
    }

    /** Token'dan subject döndürür. */
    public String extractUsername(String token) {
        return getAllClaims(token).getSubject();
    }

    /** Token'dan userId/uid/id claim'lerinden birini Long olarak döndürür (yoksa null). */
    public Long extractUserId(String token) {
        Claims c = getAllClaims(token);
        Object v = c.get("userId");
        if (v == null) v = c.get("uid");
        if (v == null) v = c.get("id");
        if (v instanceof Number n) return n.longValue();
        if (v instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    /** Kullanıcı adı tutarlı ve token süresi dolmamış mı? */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        String username = extractUsername(token);
        return username != null
                && username.equals(userDetails.getUsername())
                && !isExpired(token);
    }

    // ---- yardımcılar ----
    private boolean isExpired(String token) {
        Date exp = getAllClaims(token).getExpiration();
        return exp != null && exp.before(new Date());
    }

    private Claims getAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(jwtSigningKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}