package bank.payday.transactionservice.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "transactions",
        indexes = {
                @Index(name = "idx_tx_from", columnList = "from_account_id"),
                @Index(name = "idx_tx_to", columnList = "to_account_id"),
                @Index(name = "idx_tx_timestamp", columnList = "timestamp")
        }
)
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="from_account_id", nullable = false)
    private Long fromAccountId;

    @Column(name="to_account_id", nullable = false)
    private Long toAccountId;

    @Column(name="amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name="timestamp", nullable = false)
    private LocalDateTime timestamp;

    // İsteğe bağlı açıklama + idem key (controller’daki idempotency ile uyumlu)
    @Column(name="description", length = 255)
    private String description;

    @Column(name="idempotency_key", length = 64)
    private String idempotencyKey;

    @PrePersist
    public void prePersist() {
        if (this.timestamp == null) this.timestamp = LocalDateTime.now();
    }

    // ---- Getters & Setters ----
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFromAccountId() { return fromAccountId; }
    public void setFromAccountId(Long fromAccountId) { this.fromAccountId = fromAccountId; }

    public Long getToAccountId() { return toAccountId; }
    public void setToAccountId(Long toAccountId) { this.toAccountId = toAccountId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}