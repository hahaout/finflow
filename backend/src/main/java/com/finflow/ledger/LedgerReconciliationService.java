package com.finflow.ledger;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerReconciliationService {

    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerReconciliationService(
            LedgerEntryRepository ledgerEntryRepository
    ) {
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional(readOnly = true)
    public boolean isBalanced() {

        BigDecimal totalDebits =
                ledgerEntryRepository.getTotalByType(
                        LedgerEntryType.DEBIT
                );

        BigDecimal totalCredits =
                ledgerEntryRepository.getTotalByType(
                        LedgerEntryType.CREDIT
                );

        return totalDebits.compareTo(totalCredits) == 0;
    }
}