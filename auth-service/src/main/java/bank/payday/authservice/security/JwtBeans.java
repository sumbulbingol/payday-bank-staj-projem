package bank.payday.authservice.security;

import bank.payday.authservice.service.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 * APP_JWT_SECRET (base64) -> SecretKey -> JwtService
 */
@Configuration
public class JwtBeans {

    @Bean
    public SecretKey jwtSigningKey() {
        String b64 = System.getenv("APP_JWT_SECRET");
        if (b64 == null || b64.isBlank()) {
            throw new IllegalStateException("APP_JWT_SECRET env var is missing");
        }
        byte[] keyBytes = Base64.getDecoder().decode(b64);
        // HS256 = HmacSHA256
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtService jwtService(SecretKey jwtSigningKey) {
        return new JwtService(jwtSigningKey);
    }
}