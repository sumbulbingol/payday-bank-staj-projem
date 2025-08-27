package bank.payday.apigateway.security;

import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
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
            var req = exchange.getRequest().mutate()
                    .header("X-User-Name", auth.getName())
                    .build();
            return chain.filter(exchange.mutate().request(req).build());
        }
        return chain.filter(exchange);
    }

    @Override public int getOrder() { return -1; }
}