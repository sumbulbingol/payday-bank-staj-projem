package bank.payday.accountservice.controller;

import bank.payday.accountservice.dto.AccountSummaryResponse;
import bank.payday.accountservice.dto.OpenAccountRequest;
import bank.payday.accountservice.dto.TransferRequest;
import bank.payday.accountservice.model.Account;
import bank.payday.accountservice.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/accounts")
public class AccountController {
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/create") // eski uç, uyumluluk için
    public ResponseEntity<Account> create(@RequestBody Account account) {
        return ResponseEntity.ok(accountService.create(account));
    }

    @PostMapping
    public ResponseEntity<Account> open(@Valid @RequestBody OpenAccountRequest req) {
        Account created = accountService.openAccount(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // --- Tekil hesap: iki path de çalışsın ---
    @GetMapping("/{id}")
    public ResponseEntity<Account> getById(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getById(id));
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<Account> getByIdAlt(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getById(id));
    }

    // --- userId + aktif filtresi (String olarak alıp parse ediyoruz) ---
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Account>> getByUserId(
            @PathVariable Long userId,
            @RequestParam(value = "active", required = false) String active
    ) {
        Boolean activeBool = (active == null ? null : Boolean.parseBoolean(active));
        return ResponseEntity.ok(accountService.findByUserId(userId, activeBool));
    }

    @GetMapping("/summary")
    public ResponseEntity<List<AccountSummaryResponse>> activeSummaries(@RequestParam Long userId) {
        return ResponseEntity.ok(accountService.getActiveSummaries(userId));
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@RequestBody TransferRequest req) {
        if (req.getFromAccountId() == null || req.getToAccountId() == null || req.getAmount() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "fromAccountId, toAccountId ve amount zorunludur"));
        }
        if (req.getFromAccountId().equals(req.getToAccountId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "fromAccountId ve toAccountId farklı olmalı"));
        }
        BigDecimal amount = req.getAmount();
        if (amount.signum() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "Amount must be positive"));
        }
        accountService.transfer(req.getFromAccountId(), req.getToAccountId(), amount);
        return ResponseEntity.ok(Map.of("status", "OK"));
    }
}