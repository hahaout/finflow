package com.finflow.account;

import java.math.BigDecimal;
import com.finflow.customer.*;
import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ownerName;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;

    // Detects concurrent updates and prevents stale data from overwriting newer data.
    @Version
    private Long version;
    
    protected Account() {
    }

    public Account(String ownerName, BigDecimal balance, Customer customer) {
        this.ownerName = ownerName;
        this.balance = balance;
        this.customer = customer;
    }

    public Long getId() {
        return id;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void debit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Debit amount must be positive"
            );
        }

        if (this.balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient funds"
            );
        }

        this.balance = this.balance.subtract(amount);
    }

    public void credit(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Credit amount must be positive"
            );
        }

        this.balance = this.balance.add(amount);
    }
    
    public AccountStatus getStatus() {
        return status;
    }

    public void freeze() {
        if (status != AccountStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active accounts can be frozen"
            );
        }

        status = AccountStatus.FROZEN;
    }

    public void activate() {
        if (status != AccountStatus.FROZEN) {
            throw new IllegalStateException(
                    "Only frozen accounts can be activated"
            );
        }

        status = AccountStatus.ACTIVE;
    }

    public void close() {
        if (status != AccountStatus.ACTIVE
                && status != AccountStatus.FROZEN) {
            throw new IllegalStateException(
                    "Account cannot be closed"
            );
        }

        if (balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException(
                    "Account balance must be zero before closure"
            );
        }

        status = AccountStatus.CLOSED;
    }
}