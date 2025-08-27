package bank.payday.transactionservice.service;

import bank.payday.transactionservice.exception.AccountNotFoundException;
import bank.payday.transactionservice.exception.InsufficientFundsException;
import bank.payday.transactionservice.model.OutboxEvent;
import bank.payday.transactionservice.model.OutboxStatus;
import bank.payday.transactionservice.model.Transaction;
import bank.payday.transactionservice.repository.OutboxEventRepository;
import bank.payday.transactionservice.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final OutboxEventRepository outboxRepository;
    private final WebClient accountClient;
    private final ObjectMapper om = new ObjectMapper();

    public TransactionService(
            TransactionRepository transactionRepository,
            OutboxEventRepository outboxRepository,
            // Önce account.base-url, yoksa account.service.base-url, o da yoksa localhost:8082
            @Value("${account.base-url:${account.service.base-url:http://localhost:8082}}")
            String accountBaseUrl
    ) {
        this.transactionRepository = transactionRepository;
        this.outboxRepository = outboxRepository;

        // ÖNEMLİ: Burada düz WebClient.builder() kullanıyoruz (LoadBalancer yok).
        // LoadBalanced builder, 'localhost' için Eureka kaydı arar ve 500’e düşer.
        this.accountClient = WebClient.builder()
                .baseUrl(accountBaseUrl)
                .build();
    }

    public Transaction transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (fromAccountId == null || toAccountId == null)
            throw new IllegalArgumentException("Account ids must be provided");
        if (fromAccountId.equals(toAccountId))
            throw new IllegalArgumentException("fromAccountId and toAccountId must be different");
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive");

        // 1) account-service üzerinde transfer
        HttpStatusCode status = accountClient.post()
                .uri("/accounts/transfer")
                .bodyValue(Map.of(
                        "fromAccountId", fromAccountId,
                        "toAccountId", toAccountId,
                        "amount", amount
                ))
                .exchangeToMono(resp -> {
                    HttpStatusCode sc = resp.statusCode();
                    if (sc.is2xxSuccessful()) return Mono.just(sc);

                    return resp.bodyToMono(String.class).defaultIfEmpty("")
                            .flatMap(body -> {
                                int code = sc.value();
                                if (code == 404) {
                                    return Mono.error(new AccountNotFoundException("Account not found"));
                                } else if (code == 409) {
                                    return Mono.error(new InsufficientFundsException(fromAccountId, amount));
                                } else if (code >= 400 && code < 500) {
                                    return Mono.error(new IllegalArgumentException("Downstream 4xx: " + body));
                                } else {
                                    return Mono.error(new IllegalStateException("Downstream 5xx: " + body));
                                }
                            });
                })
                .block();

        // 2) başarılıysa transaction kaydı
        Transaction tx = new Transaction();
        tx.setFromAccountId(fromAccountId);
        tx.setToAccountId(toAccountId);
        tx.setAmount(amount);
        tx = transactionRepository.save(tx);

        // 3) Outbox: TransferPerformed event’i
        try {
            OutboxEvent ev = new OutboxEvent();
            ev.setAggregateType("Transaction");
            ev.setAggregateId(String.valueOf(tx.getId()));
            ev.setEventType("TransferPerformed");
            ev.setPayload(om.writeValueAsString(Map.of(
                    "transactionId", tx.getId(),
                    "fromAccountId", tx.getFromAccountId(),
                    "toAccountId", tx.getToAccountId(),
                    "amount", tx.getAmount()
            )));
            ev.setStatus(OutboxStatus.NEW);
            outboxRepository.save(ev);
        } catch (Exception ignored) {
            // JSON serialize hatası akışı bozmasın
        }

        return tx;
    }

    public List<Transaction> history(Long accountId) {
        return transactionRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
    }
}