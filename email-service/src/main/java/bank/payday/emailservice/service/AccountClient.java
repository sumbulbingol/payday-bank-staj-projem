package bank.payday.emailservice.service;

import bank.payday.emailservice.dto.AccountDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class AccountClient {
    private final WebClient client;

    public AccountClient(
            WebClient.Builder builder,
            @Value("${account.base-url:http://localhost:8082}") String baseUrl
    ) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    public AccountDto getAccount(long accountId) {
        return client.get()
                .uri("/accounts/{id}", accountId)
                .retrieve()
                .bodyToMono(AccountDto.class)
                .block();
    }
}