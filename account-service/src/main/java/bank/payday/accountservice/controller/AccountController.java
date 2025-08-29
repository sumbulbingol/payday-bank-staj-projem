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

    /* ---------- HESAP OLUŞTURMA (eski uç uyumluluk) ----------
       İstemciden gelen userId’yi dikkate almıyoruz; her zaman X-User-Id’yi set ediyoruz. */
    @PostMapping("/create")
    public ResponseEntity<?> create(
            @RequestBody Account account,
            @RequestHeader(value = "X-User-Id", required = false) Long authUserId
    ) {
        if (authUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Missing X-User-Id header"));
        }
        account.setUserId(authUserId); // <- daima oturumdaki kullanıcıya aç
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.create(account));
    }

    /* ---------- HESAP AÇMA (yeni uç) ----------
       İstemciden gelen userId’yi yok sayıp X-User-Id ile override ediyoruz. */
    @PostMapping
    public ResponseEntity<?> open(
            @Valid @RequestBody OpenAccountRequest req,
            @RequestHeader(value = "X-User-Id", required = false) Long authUserId
    ) {
        if (authUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Missing X-User-Id header"));
        }
        req.setUserId(authUserId); // <- daima oturumdaki kullanıcı
        Account created = accountService.openAccount(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /* ---------- Tekil hesap (değişmedi) ---------- */
    @GetMapping("/{id}")
    public ResponseEntity<Account> getById(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getById(id));
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<Account> getByIdAlt(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getById(id));
    }

    /* ---------- Kullanıcının hesapları ----------
       Path’te gelen userId size ait değilse 403 yerine “sizin” hesaplarınızı döndürüyoruz. */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getByUserId(
            @PathVariable Long userId,
            @RequestParam(value = "active", required = false) String active,
            @RequestHeader(value = "X-User-Id", required = false) Long authUserId
    ) {
        if (authUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Missing X-User-Id header"));
        }
        Boolean activeBool = (active == null ? null : Boolean.parseBoolean(active));
        Long effectiveUserId = authUserId; // <- daima oturumdaki kullanıcı
        return ResponseEntity.ok(accountService.findByUserId(effectiveUserId, activeBool));
    }

    /* ---------- Aktif hesap özetleri ----------
       Aynı şekilde daima oturumdaki kullanıcıya göre çalıştırıyoruz. */
    @GetMapping("/summary")
    public ResponseEntity<?> activeSummaries(
            @RequestParam Long userId,
            @RequestHeader(value = "X-User-Id", required = false) Long authUserId
    ) {
        if (authUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Missing X-User-Id header"));
        }
        return ResponseEntity.ok(accountService.getActiveSummaries(authUserId));
    }

    /* ---------- Transfer (değişmedi) ---------- */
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