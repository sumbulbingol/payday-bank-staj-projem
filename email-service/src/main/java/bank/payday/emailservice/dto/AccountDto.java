package bank.payday.emailservice.dto;

import java.math.BigDecimal;

public record AccountDto(
        Long id,
        Long userId,
        String accountType,
        BigDecimal balance,
        String accountNo,
        String currency,
        boolean active
) {}