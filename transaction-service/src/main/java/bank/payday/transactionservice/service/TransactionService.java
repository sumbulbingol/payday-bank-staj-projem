package bank.payday.transactionservice.service;

import bank.payday.transactionservice.exception.AccountNotFoundException;
import bank.payday.transactionservice.exception.InsufficientFundsException;
import bank.payday.transactionservice.model.Transaction;
import bank.payday.transactionservice.repository.TransactionRepository;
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
    private final WebClient accountClient;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
        // DİKKAT: load-balancer yok; direkt localhost’a giden client
        this.accountClient = WebClient.builder()
                .baseUrl("http://localhost:8082")
                .build();
    }

    public Transaction transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (fromAccountId == null || toAccountId == null) {
            throw new IllegalArgumentException("Account ids must be provided");
        }
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("fromAccountId and toAccountId must be different");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        // 1) account-service üzerinde transferi yap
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

        // 2) başarılıysa transaction kaydını oluştur
        Transaction tx = new Transaction();
        tx.setFromAccountId(fromAccountId);
        tx.setToAccountId(toAccountId);
        tx.setAmount(amount);
        return transactionRepository.save(tx);
    }

    public List<Transaction> history(Long accountId) {
        return transactionRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
    }
}