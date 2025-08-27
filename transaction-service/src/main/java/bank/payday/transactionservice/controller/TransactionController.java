package bank.payday.transactionservice.controller;

import bank.payday.transactionservice.dto.TransferRequest;
import bank.payday.transactionservice.model.Transaction;
import bank.payday.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/transactions")
@Validated
public class TransactionController {

    private static final Logger log = LoggerFactory.getLogger(TransactionController.class);

    private final TransactionService transactionService;

    private final IdempotencyCache idempotencyCache = new IdempotencyCache(Duration.ofHours(24));
    private final InProgressRegistry inProgressRegistry = new InProgressRegistry();

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(
            @Valid @RequestBody TransferRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idemKey
    ) {
        if (idemKey == null || idemKey.isBlank()) {
            Transaction tx = transactionService.transfer(req.fromAccountId(), req.toAccountId(), req.amount());
            return ResponseEntity.ok(tx);
        }

        String requestSig = buildSignature(req.fromAccountId(), req.toAccountId(), req.amount());
        log.debug("IdemKey={} requestSig={}", idemKey, requestSig);

        Optional<CachedResult> cachedOpt = idempotencyCache.get(idemKey);
        if (cachedOpt.isPresent()) {
            CachedResult cached = cachedOpt.get();
            log.debug("IdemKey={} cachedSig={}", idemKey, cached.signature());
            if (!Objects.equals(cached.signature(), requestSig)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                        "message", "Idempotency-Key re-used with different request body",
                        "key", idemKey,
                        "cachedSignature", cached.signature(),
                        "requestSignature", requestSig
                ));
            }
            return ResponseEntity.ok(cached.tx());
        }

        InProgressRegistry.State state = inProgressRegistry.start(idemKey, requestSig);
        if (state == InProgressRegistry.State.SAME_KEY_DIFFERENT_SIGNATURE) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "message", "Transfer already in progress for this Idempotency-Key with different request body",
                    "key", idemKey
            ));
        }
        if (state == InProgressRegistry.State.ALREADY_IN_PROGRESS) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "message", "Transfer already in progress for this Idempotency-Key",
                    "key", idemKey
            ));
        }

        try {
            Transaction tx = transactionService.transfer(req.fromAccountId(), req.toAccountId(), req.amount());
            idempotencyCache.put(idemKey, new CachedResult(requestSig, tx, Instant.now()));
            return ResponseEntity.ok(tx);
        } finally {
            inProgressRegistry.finish(idemKey);
        }
    }

    @GetMapping("/history/{accountId}")
    public ResponseEntity<List<Transaction>> history(@PathVariable @Positive Long accountId) {
        return ResponseEntity.ok(transactionService.history(accountId));
    }

    private static String buildSignature(Long fromId, Long toId, BigDecimal amount) {
        String normalized = (amount == null) ? "0" : amount.stripTrailingZeros().toPlainString();
        return fromId + ":" + toId + ":" + normalized;
    }

    // ---- basit TTL cache & concurrency guard ----
    static final class IdempotencyCache {
        private final ConcurrentHashMap<String, CachedResult> map = new ConcurrentHashMap<>();
        private final Duration ttl;

        IdempotencyCache(Duration ttl) { this.ttl = ttl; }

        Optional<CachedResult> get(String key) {
            CachedResult cr = map.get(key);
            if (cr == null) return Optional.empty();
            if (Instant.now().isAfter(cr.storedAt().plus(ttl))) {
                map.remove(key);
                return Optional.empty();
            }
            return Optional.of(cr);
        }
        void put(String key, CachedResult value) {
            if (map.size() % 64 == 0) {
                Instant now = Instant.now();
                map.entrySet().removeIf(e -> now.isAfter(e.getValue().storedAt().plus(ttl)));
            }
            map.put(key, value);
        }
    }
    record CachedResult(String signature, Transaction tx, Instant storedAt) { }

    static final class InProgressRegistry {
        private final ConcurrentHashMap<String, String> inProgress = new ConcurrentHashMap<>();
        enum State { STARTED, ALREADY_IN_PROGRESS, SAME_KEY_DIFFERENT_SIGNATURE }
        State start(String key, String signature) {
            String existing = inProgress.putIfAbsent(key, signature);
            if (existing == null) return State.STARTED;
            if (!Objects.equals(existing, signature)) return State.SAME_KEY_DIFFERENT_SIGNATURE;
            return State.ALREADY_IN_PROGRESS;
        }
        void finish(String key) { inProgress.remove(key); }
    }
}