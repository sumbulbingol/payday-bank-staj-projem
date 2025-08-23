package bank.payday.accountservice.controller;

import bank.payday.accountservice.dto.TransferRequest;
import bank.payday.accountservice.model.Account;
import bank.payday.accountservice.service.AccountService;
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

    @PostMapping("/create")
    public ResponseEntity<Account> create(@RequestBody Account account) {
        return ResponseEntity.ok(accountService.create(account));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Account>> getByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(accountService.findByUserId(userId));
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@RequestBody TransferRequest req) {
        // ---- Basit validasyonlar (Controller tarafı) ----
        if (req.getFromAccountId() == null || req.getToAccountId() == null || req.getAmount() == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "fromAccountId, toAccountId ve amount zorunludur"
            ));
        }

        // Aynı hesaba transferi reddet
        if (req.getFromAccountId().equals(req.getToAccountId())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "fromAccountId ve toAccountId farklı olmalı"
            ));
        }

        BigDecimal amount = req.getAmount();
        if (amount.signum() <= 0) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Amount must be positive"
            ));
        }

        // Servis katmanı: 404 (hesap bulunamadı), 409 (yetersiz bakiye) gibi durumları zaten yönetiyor
        accountService.transfer(req.getFromAccountId(), req.getToAccountId(), amount);
        return ResponseEntity.ok(Map.of("status", "OK"));
    }
}