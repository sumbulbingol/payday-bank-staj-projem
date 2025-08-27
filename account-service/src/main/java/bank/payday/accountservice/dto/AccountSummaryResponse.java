package bank.payday.accountservice.dto;

import java.math.BigDecimal;

public class AccountSummaryResponse {
    private String accountNo;
    private String accountType;
    private BigDecimal balance;

    public AccountSummaryResponse() { }

    public AccountSummaryResponse(String accountNo, String accountType, BigDecimal balance) {
        this.accountNo = accountNo;
        this.accountType = accountType;
        this.balance = balance;
    }

    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}