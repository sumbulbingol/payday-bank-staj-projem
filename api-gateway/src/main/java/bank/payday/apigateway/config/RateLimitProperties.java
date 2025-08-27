package bank.payday.apigateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "gateway.ratelimit")
public class RateLimitProperties {

    private boolean enabled = true;

    // Varsayılan kural
    private Rule defaultRule = new Rule(300, Duration.ofSeconds(60));

    // Pattern bazlı kurallar
    private List<PathRule> paths = new ArrayList<>();

    // 429 Retry-After (saniye)
    private int retryAfterSeconds = 60;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Rule getDefaultRule() { return defaultRule; }
    public void setDefaultRule(Rule defaultRule) { this.defaultRule = defaultRule; }

    public List<PathRule> getPaths() { return paths; }
    public void setPaths(List<PathRule> paths) { this.paths = paths; }

    public int getRetryAfterSeconds() { return retryAfterSeconds; }
    public void setRetryAfterSeconds(int retryAfterSeconds) { this.retryAfterSeconds = retryAfterSeconds; }

    // ---- İç sınıflar ----
    public static class Rule {
        private int limit;           // pencere başına izin verilen istek sayısı
        private Duration window;     // pencere süresi

        public Rule() {}
        public Rule(int limit, Duration window) {
            this.limit = limit; this.window = window;
        }

        public int getLimit() { return limit; }
        public void setLimit(int limit) { this.limit = limit; }

        public Duration getWindow() { return window; }
        public void setWindow(Duration window) { this.window = window; }
    }

    public static class PathRule extends Rule {
        private String name = "default";
        private String pattern; // Ant-style: /transactions/** gibi

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getPattern() { return pattern; }
        public void setPattern(String pattern) { this.pattern = pattern; }
    }
}