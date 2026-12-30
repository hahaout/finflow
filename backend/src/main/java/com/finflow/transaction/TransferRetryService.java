package com.finflow.transaction;

import org.springframework.stereotype.Service;

import com.finflow.customer.CustomerService;

@Service
public class TransferRetryService {

    private final TransferService transferService;

    public TransferRetryService(TransferService transferService) {
        this.transferService = transferService;
    }

    public TransferResponse transferWithRetry(
            Long customerId,
            Long senderId,
            Long receiverId,
            java.math.BigDecimal amount,
            String idempotencyKey
    ) {
        int maxAttempts = 3;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return transferService.transfer(
                        customerId,
                        senderId,
                        receiverId,
                        amount,
                        idempotencyKey
                );
            } catch (org.springframework.dao.PessimisticLockingFailureException e) {
                if (attempt == maxAttempts) {
                    throw e;
                }

                try {
                    Thread.sleep(100L * attempt);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(
                            "Transfer retry interrupted",
                            interruptedException
                    );
                }
            }
        }

        throw new IllegalStateException("Transfer retry failed");
    }
}