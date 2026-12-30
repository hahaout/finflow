package com.finflow.ledger;

import com.finflow.account.Account;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class LedgerService {

    private final LedgerTransactionRepository transactionRepository;
    private final LedgerEntryRepository entryRepository;

    public LedgerService(
            LedgerTransactionRepository transactionRepository,
            LedgerEntryRepository entryRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.entryRepository = entryRepository;
    }

    public void recordTransfer(
            Account sender,
            Account receiver,
            BigDecimal amount
    ) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invalid transfer amount");
        }

        LedgerTransaction transaction =
                transactionRepository.save(
                        new LedgerTransaction("Account transfer")
                );

        LedgerEntry debit = new LedgerEntry(
                transaction,
                sender,
                LedgerEntryType.DEBIT,
                amount
        );

        LedgerEntry credit = new LedgerEntry(
                transaction,
                receiver,
                LedgerEntryType.CREDIT,
                amount
        );

        entryRepository.save(debit);
        entryRepository.save(credit);
    }
}