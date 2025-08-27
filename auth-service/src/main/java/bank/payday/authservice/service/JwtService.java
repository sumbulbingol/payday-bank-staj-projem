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

    /** 1 saat geçerli token üretir */
    public String generate(String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusSeconds(60 * 60)))
                .signWith(jwtSigningKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Filtrenin çağırdığı eski isim: token'dan subject döndürür. */
    public String extractUsername(String token) {
        return getAllClaims(token).getSubject();
    }

    /** Filtrenin çağırdığı eski isim: kullanıcı adı tutarlı ve token süresi dolmamış mı? */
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