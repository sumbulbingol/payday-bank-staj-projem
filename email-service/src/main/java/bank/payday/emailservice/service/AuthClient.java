package bank.payday.emailservice.service;

import bank.payday.emailservice.dto.UserProfileDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class AuthClient {
    private final WebClient client;
    private final String profilePathTemplate;

    public AuthClient(
            WebClient.Builder builder,
            @Value("${auth.base-url:http://localhost:8081}") String baseUrl,
            @Value("${auth.profile-path:/users/{userId}/profile}") String profilePathTemplate
    ) {
        this.client = builder.baseUrl(baseUrl).build();
        this.profilePathTemplate = profilePathTemplate;
    }

    public UserProfileDto getUserProfile(long userId) {
        return client.get()
                .uri(uriBuilder -> uriBuilder.path(profilePathTemplate).build(userId))
                .retrieve()
                .bodyToMono(UserProfileDto.class)
                .block();
    }
}