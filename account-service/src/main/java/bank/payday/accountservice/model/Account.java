package bank.payday.accountservice.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "accounts", indexes = {
        @Index(name = "idx_accounts_user_id", columnList = "user_id"),
        @Index(name = "uk_accounts_account_no", columnList = "account_no", unique = true)
})
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Auth/kullanıcı mikroservisindeki numeric ID */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Mevcut projeyle uyum için String tutuyoruz (CHECKING / SAVINGS vb.) */
    @NotBlank
    @Column(name = "account_type", nullable = false, length = 32)
    private String accountType;

    @Column(name = "balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    /** Yeni alanlar */
    // DB migrasyonu tamamlanana kadar nullable bırakıyoruz; değer zorunluluğunu @PrePersist sağlıyor.
    @Column(name = "account_no", nullable = true, unique = true, length = 32)
    private String accountNo;

    @Column(name = "currency", nullable = true, length = 8)
    private String currency = "TRY";

    @Column(name = "active", nullable = true)
    private Boolean active = Boolean.TRUE;

    @Version
    private Long version; // optimistic locking

    @PrePersist
    void prePersist() {
        if (accountNo == null || accountNo.isBlank()) {
            this.accountNo = "ACC-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        }
        if (balance == null) balance = BigDecimal.ZERO;
        if (currency == null || currency.isBlank()) currency = "TRY";
        if (accountType == null || accountType.isBlank()) accountType = "CHECKING";
        if (active == null) active = Boolean.TRUE;
    }

    // getters & setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}