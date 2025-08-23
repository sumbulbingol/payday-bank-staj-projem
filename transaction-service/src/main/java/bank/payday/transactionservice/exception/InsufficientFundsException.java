package bank.payday.transactionservice.exception;
import java.math.BigDecimal;
public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(Long id, BigDecimal requested) {
        super("Insufficient funds on account " + id + " for " + requested);
    }
}