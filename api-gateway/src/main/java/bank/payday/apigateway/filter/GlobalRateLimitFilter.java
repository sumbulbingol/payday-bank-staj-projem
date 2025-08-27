package bank.payday.apigateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sabit pencereli rate limit filtresi.
 *  - auth_login   : 5 / dk
 *  - auth_me      : 100 / dk
 *  - transactions : 50 / dk
 *  - global       : 500 / dk
 * Limit aşımında Retry-After ve X-Rate-Limit-* başlıkları döner.
 */
@Component
public class GlobalRateLimitFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(GlobalRateLimitFilter.class);

    private final Map<String, RateLimitBucket> buckets = new ConcurrentHashMap<>();
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public GlobalRateLimitFilter() {
        buckets.put("auth_login",   new RateLimitBucket(5,   Duration.ofMinutes(1)));
        buckets.put("auth_me",      new RateLimitBucket(100, Duration.ofMinutes(1)));
        buckets.put("transactions", new RateLimitBucket(50,  Duration.ofMinutes(1)));
        buckets.put("global",       new RateLimitBucket(500, Duration.ofMinutes(1)));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String bucketName = resolveBucketKey(request);
        RateLimitBucket bucket = buckets.getOrDefault(bucketName, buckets.get("global"));

        String clientId = resolveClientId(request);
        String key = bucketName + ":" + clientId;

        ConsumeResult res = tryConsume(bucket, key);
        if (!res.allowed) {
            if (log.isDebugEnabled()) {
                log.debug("429 Too Many Requests - bucket={} clientId={} limit={} remaining={} retryAfter={}s",
                        bucketName, clientId, bucket.limit, res.remaining, res.retryAfterSec);
            }
            return tooMany(exchange, bucketName, bucket.limit, res.remaining, res.retryAfterSec);
        }

        return chain.filter(exchange);
    }

    private String resolveBucketKey(ServerHttpRequest request) {
        String path = request.getPath().value();
        if (path.startsWith("/auth/login")) return "auth_login";
        if (path.startsWith("/auth/me"))    return "auth_me";
        if (path.startsWith("/transactions")) return "transactions";
        return "global";
    }

    private String resolveClientId(ServerHttpRequest request) {
        String xff = request.getHeaders().getFirst("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            int comma = xff.indexOf(',');
            return (comma > -1 ? xff.substring(0, comma) : xff).trim();
        }
        InetSocketAddress ra = request.getRemoteAddress();
        if (ra != null && ra.getAddress() != null) return ra.getAddress().getHostAddress();
        return "unknown";
    }

    private ConsumeResult tryConsume(RateLimitBucket bucket, String key) {
        Counter ctr = counters.computeIfAbsent(key, k -> new Counter(0, System.currentTimeMillis()));
        synchronized (ctr) {
            long now = System.currentTimeMillis();
            long windowMs = bucket.period.toMillis();

            if (now - ctr.windowStart >= windowMs) {
                ctr.windowStart = now;
                ctr.count = 0;
            }

            if (ctr.count < bucket.limit) {
                ctr.count++;
                int remaining = Math.max(0, bucket.limit - ctr.count);
                return new ConsumeResult(true, remaining, 0);
            } else {
                long retryAfterMs = (ctr.windowStart + windowMs) - now;
                long retryAfterSec = Math.max(1, (retryAfterMs + 999) / 1000);
                int remaining = 0;
                return new ConsumeResult(false, remaining, retryAfterSec);
            }
        }
    }

    private Mono<Void> tooMany(ServerWebExchange exchange,
                               String bucketName, int limit, int remaining, long retryAfterSec) {
        ServerHttpResponse resp = exchange.getResponse();
        resp.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        resp.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        resp.getHeaders().set("Retry-After", String.valueOf(retryAfterSec));
        resp.getHeaders().set("X-Rate-Limit-Bucket", bucketName);
        resp.getHeaders().set("X-Rate-Limit-Limit", String.valueOf(limit));
        resp.getHeaders().set("X-Rate-Limit-Remaining", String.valueOf(remaining));

        String body = String.format(
                "{\"message\":\"Too Many Requests\",\"bucket\":\"%s\",\"limit\":%d,\"retryAfter\":%d}",
                bucketName, limit, retryAfterSec
        );
        return resp.writeWith(Mono.just(resp.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }

    @Override
    public int getOrder() { return -100; }

    // ==== yardımcı sınıflar ====
    private static final class RateLimitBucket {
        final int limit;
        final Duration period;
        RateLimitBucket(int limit, Duration period) { this.limit = limit; this.period = period; }
    }
    private static final class Counter {
        int count;
        long windowStart;
        Counter(int count, long windowStart) { this.count = count; this.windowStart = windowStart; }
    }
    private static final class ConsumeResult {
        final boolean allowed;
        final int remaining;
        final long retryAfterSec;
        ConsumeResult(boolean allowed, int remaining, long retryAfterSec) {
            this.allowed = allowed; this.remaining = remaining; this.retryAfterSec = retryAfterSec;
        }
    }
}