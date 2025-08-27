package bank.payday.accountservice.service;

import bank.payday.accountservice.dto.AccountSummaryResponse;
import bank.payday.accountservice.dto.OpenAccountRequest;
import bank.payday.accountservice.exception.AccountNotFoundException;
import bank.payday.accountservice.exception.InsufficientFundsException;
import bank.payday.accountservice.model.Account;
import bank.payday.accountservice.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {
    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    /** Eski uçla uyum için bırakıldı */
    public Account create(Account account) {
        if (account.getBalance() == null) account.setBalance(BigDecimal.ZERO);
        if (account.getCurrency() == null || account.getCurrency().isBlank()) account.setCurrency("TRY");
        if (account.getAccountType() == null || account.getAccountType().isBlank()) account.setAccountType("CHECKING");
        return accountRepository.save(account);
    }

    /** Yeni: hesap açma (POST /accounts) */
    @Transactional
    public Account openAccount(OpenAccountRequest req) {
        if (req.getInitialDeposit() != null && req.getInitialDeposit().signum() < 0) {
            throw new IllegalArgumentException("Initial deposit cannot be negative");
        }
        Account acc = new Account();
        acc.setUserId(req.getUserId());
        acc.setAccountType(req.getAccountType());
        acc.setCurrency(req.getCurrency());
        // active null gelirse default true
        Boolean activeBoxed = req.getActive();
        acc.setActive(activeBoxed == null ? true : activeBoxed);
        acc.setBalance(req.getInitialDeposit() == null ? BigDecimal.ZERO : req.getInitialDeposit());
        return accountRepository.save(acc);
    }

    /** Yeni: tekil hesap getir */
    public Account getById(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found"));
    }

    public List<Account> findByUserId(Long userId) {
        return accountRepository.findByUserId(userId);
    }

    /** Yeni: userId + opsiyonel active filtresi */
    public List<Account> findByUserId(Long userId, Boolean active) {
        if (active == null) return accountRepository.findByUserId(userId);
        return accountRepository.findByUserIdAndActive(userId, active.booleanValue());
    }

    /** Aktif hesaplar için özet DTO */
    public List<AccountSummaryResponse> getActiveSummaries(Long userId) {
        return accountRepository.findByUserIdAndActiveTrue(userId)
                .stream()
                .map(a -> new AccountSummaryResponse(a.getAccountNo(), a.getAccountType(), a.getBalance()))
                .toList();
    }

    @Transactional
    public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        Account from = accountRepository.findById(fromAccountId)
                .orElseThrow(() -> new AccountNotFoundException("From account not found"));
        Account to = accountRepository.findById(toAccountId)
                .orElseThrow(() -> new AccountNotFoundException("To account not found"));

        if (from.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        accountRepository.save(from);
        accountRepository.save(to);
    }
}