package bank.payday.accountservice.repository;

import bank.payday.accountservice.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findByUserId(Long userId);
    List<Account> findByUserIdAndActiveTrue(Long userId);
    List<Account> findByUserIdAndActive(Long userId, boolean active);
    Optional<Account> findByAccountNo(String accountNo);
}