package bank.payday.authservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Basit sabit pencere (fixed-window) rate limit filtresi.
 * IP + bucket (login/register/me) başına sayaç tutar.
 * Limit aşımlarında Retry-After ve X-Rate-Limit-* başlıkları döner.
 */
@Slf4j
@Component
@Order(5)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;

    private static final int REGISTER_LIMIT = 5;   // IP başına /dk
    private static final int LOGIN_LIMIT    = 5;   // IP başına /dk
    private static final int AUTH_ME_LIMIT  = 100; // IP başına /dk

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final class Counter {
        volatile long windowStartMs;
        final AtomicInteger count = new AtomicInteger(0);
        Counter(long start) { this.windowStartMs = start; }
    }

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        // Sadece /auth/(login|register|signup|signup-profile|me) (versiyonlu yollar dahil) için çalışsın
        return !(uri.matches(".*/auth/(login|register|signup|signup-profile)$") || uri.matches(".*/auth/me$"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        final String ip  = request.getRemoteAddr();
        final String uri = request.getRequestURI();

        final String bucket;
        final int limit;
        if (uri.matches(".*/auth/(register|signup|signup-profile)$")) {
            bucket = "register";
            limit = REGISTER_LIMIT;
        } else if (uri.matches(".*/auth/login$")) {
            bucket = "login";
            limit = LOGIN_LIMIT;
        } else { // .*/auth/me$
            bucket = "auth_me";
            limit = AUTH_ME_LIMIT;
        }

        final long now = Instant.now().toEpochMilli();
        final String key = ip + ":" + bucket;

        // pencereyi aç/yenile
        Counter c = counters.compute(key, (k, old) -> {
            if (old == null || (now - old.windowStartMs) >= WINDOW_MS) {
                return new Counter(now);
            }
            return old;
        });

        int current = c.count.incrementAndGet();

        if (current > limit) {
            long retryAfterSec = secondsUntilReset(c, now);
            int remaining = Math.max(0, limit - (current - 1));

            // --- Başlıklar ---
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSec));
            response.setHeader("X-Rate-Limit-Bucket", bucket);
            response.setHeader("X-Rate-Limit-Limit", String.valueOf(limit));
            response.setHeader("X-Rate-Limit-Remaining", String.valueOf(remaining));
            response.setContentType("application/json");

            Map<String, Object> body = Map.of(
                    "message", "Too Many Requests",
                    "bucket", bucket,
                    "limit", limit,
                    "retryAfter", retryAfterSec
            );
            MAPPER.writeValue(response.getOutputStream(), body);

            log.debug("RateLimit HIT bucket={} ip={} count={}/{} retryAfter={}s",
                    bucket, ip, current, limit, retryAfterSec);
            return;
        } else {
            log.debug("RateLimit pass bucket={} ip={} count={}/{}", bucket, ip, current, limit);
        }

        chain.doFilter(request, response);
    }

    private long secondsUntilReset(Counter c, long nowMs) {
        long end = c.windowStartMs + WINDOW_MS;
        long remainingMs = Math.max(0, end - nowMs);
        // HTTP Retry-After saniye cinsinden (en yakın üst tam saniye)
        return (remainingMs + 999) / 1000;
    }
}