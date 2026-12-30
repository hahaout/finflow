package com.finflow.ledger;

import com.finflow.account.Account;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "transaction_id")
    private LedgerTransaction transaction;

    @ManyToOne(optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LedgerEntryType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    protected LedgerEntry() {}

    public LedgerEntry(
            LedgerTransaction transaction,
            Account account,
            LedgerEntryType type,
            BigDecimal amount
    ) {
        this.transaction = transaction;
        this.account = account;
        this.type = type;
        this.amount = amount;
    }
}