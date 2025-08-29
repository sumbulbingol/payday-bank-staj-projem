package bank.payday.apigateway.security;

import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class PrincipalHeaderFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .flatMap(auth -> propagate(exchange, chain, auth))
                .switchIfEmpty(chain.filter(exchange));
    }

    private Mono<Void> propagate(ServerWebExchange exchange, GatewayFilterChain chain, Authentication auth) {
        if (auth != null && auth.isAuthenticated()) {
            String username = auth.getName();
            String userId = null;

            // JWT içindeki userId/uid/id claim’lerinden birini yakala
            if (auth instanceof JwtAuthenticationToken jat) {
                Object uid = jat.getTokenAttributes().get("userId");
                if (uid == null) uid = jat.getTokenAttributes().get("uid");
                if (uid == null) uid = jat.getTokenAttributes().get("id");
                if (uid != null) userId = String.valueOf(uid);
            }

            var reqBuilder = exchange.getRequest().mutate();

            // lambda içinde kullanılacak DEĞERLERİ final değişkenlere kopyala
            final String xUserName = username;
            final String xUserId = userId;

            reqBuilder.headers(h -> {
                h.remove("X-User-Name");
                h.remove("X-User-Id");
                h.add("X-User-Name", xUserName);
                if (xUserId != null) {
                    h.add("X-User-Id", xUserId);
                }
            });

            return chain.filter(exchange.mutate().request(reqBuilder.build()).build());
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() { return -1; }
}