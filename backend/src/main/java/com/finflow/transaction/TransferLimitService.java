package com.finflow.transaction;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

@Service
public class TransferLimitService {

    private static final BigDecimal MAX_TRANSFER =
            new BigDecimal("5000.00");

    public void validateTransferLimit(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Transfer amount must be positive"
            );
        }

        if (amount.compareTo(MAX_TRANSFER) > 0) {
            throw new IllegalArgumentException(
                    "Transfer exceeds maximum limit of 5000.00"
            );
        }
    }
}