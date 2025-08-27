package bank.payday.transactionservice.dto;

import bank.payday.transactionservice.model.TransactionType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class CreateTransactionRequest {

    @NotNull
    private Long accountId;

    @NotNull
    private TransactionType type; // DEBIT/CREDIT

    @NotNull @Digits(integer = 17, fraction = 2)
    @Positive(message = "Amount must be > 0")
    private BigDecimal amount;

    @NotBlank
    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be 3-letter uppercase (e.g. TRY, USD)")
    private String currency;

    @Size(max = 255)
    private String description;

    // idempotency (opsiyonel)
    @Size(max = 64)
    private String idempotencyKey;

    // getters & setters
    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }
    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}