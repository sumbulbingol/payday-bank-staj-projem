package bank.payday.transactionservice.controller;

import bank.payday.transactionservice.dto.TransferRequest;
import bank.payday.transactionservice.model.Transaction;
import bank.payday.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
@Validated
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<Transaction> transfer(@Valid @RequestBody TransferRequest req) {
        return ResponseEntity.ok(
                transactionService.transfer(req.fromAccountId(), req.toAccountId(), req.amount())
        );
    }

    @GetMapping("/history/{accountId}")
    public ResponseEntity<List<Transaction>> history(@PathVariable @Positive Long accountId) {
        return ResponseEntity.ok(transactionService.history(accountId));
    }
}