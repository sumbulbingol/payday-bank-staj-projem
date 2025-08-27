package bank.payday.accountservice.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class CreateAccountRequest {

    @NotNull
    private Long userId;

    @NotBlank
    @Size(max = 32)
    private String accountType; // CHECKING, SAVINGS, vb.

    @NotBlank
    @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a 3-letter ISO code")
    private String currency = "TRY";

    @NotNull
    @DecimalMin(value = "0.00", message = "Initial deposit must be >= 0")
    private BigDecimal initialDeposit;

    // İsteğe bağlı; null gelirse Account entity'deki default (true) kalır
    private Boolean active = true;

    // getters & setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public BigDecimal getInitialDeposit() { return initialDeposit; }
    public void setInitialDeposit(BigDecimal initialDeposit) { this.initialDeposit = initialDeposit; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}