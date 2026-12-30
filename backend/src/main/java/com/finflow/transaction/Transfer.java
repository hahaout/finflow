package com.finflow.transaction;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;

@Entity
@Table(name = "transfers")
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long senderAccountId;

    @Column(nullable = false)
    private Long receiverAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Instant createdAt;

    protected Transfer() {
    }

    public Transfer(
            Long senderAccountId,
            Long receiverAccountId,
            BigDecimal amount) {

        this.senderAccountId = senderAccountId;
        this.receiverAccountId = receiverAccountId;
        this.amount = amount;
        this.createdAt = Instant.now();
    }
    
    public Long getId(){
        return this.id;
    }
    
    public Long getSenderId(){
        return this.senderAccountId;
    }
    
    public Long getReceiverId(){
        return this.receiverAccountId;
    }
    
    public BigDecimal getAmount(){
        return  this.amount;
    }
}