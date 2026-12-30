package com.finflow.transaction;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.finflow.account.Account;
import com.finflow.account.AccountRepository;
import com.finflow.account.AccountStatus;
import com.finflow.audit.AuditService;
import com.finflow.customer.CustomerRepository;
import com.finflow.idempotency.IdempotencyConflictException;
import com.finflow.idempotency.IdempotencyRecord;
import com.finflow.idempotency.TransferFingerprint;
import com.finflow.ledger.LedgerService;
import com.finflow.idempotency.IdempotencyRecordRepository;



@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final LedgerService ledgerService;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final TransferRepository transferRepository;
    private final TransferLimitService transferLimitService;
    private final AuditService auditService;
        
    public TransferService(
            AccountRepository accountRepository,
            LedgerService ledgerService,
            IdempotencyRecordRepository idempotencyRepository,
            TransferRepository transferRepository,
            TransferLimitService transferLimitService,
            AuditService auditService
            
    ) {
        this.accountRepository = accountRepository;
        this.ledgerService = ledgerService;
        this.idempotencyRepository = idempotencyRepository;
        this.transferRepository = transferRepository;
        this.transferLimitService = transferLimitService;
        this.auditService = auditService;
    }

    
        
@Transactional
public TransferResponse transfer(
        Long customerId,
        Long senderId,
        Long receiverId,
        BigDecimal amount,
        String idempotencyKey
) {
        try {
    // 1. Validate request
    if (idempotencyKey == null ||
            idempotencyKey.isBlank() ||
            idempotencyKey.length() > 100) {
        throw new IllegalArgumentException("Invalid idempotency key");
    }

    if (senderId == null || receiverId == null) {
        throw new IllegalArgumentException("Account IDs are required");
    }

    if (amount == null ||
            amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException("Amount must be positive");
    }

    if (senderId.equals(receiverId)) {
        throw new IllegalArgumentException(
                "Cannot transfer to the same account"
        );
    }
    

    // 2. Generate request fingerprint
    String requestHash = TransferFingerprint.create(
            senderId, receiverId, amount
    );

    // 3. Try to reserve the idempotency key.
    // PostgreSQL inserts the record if it does not exist.
    int inserted = idempotencyRepository.insertIfAbsent(
            idempotencyKey,
            requestHash
    );

    // 4. Key already exists: handle retry.
    if (inserted == 0) {

        IdempotencyRecord existing = idempotencyRepository
                .findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new IllegalStateException(
                        "Idempotency record not found"
                ));

        if (!existing.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException(
                    "Idempotency key reused with different request"
            );
        }

        if (existing.getTransferId() == null) {
            throw new IllegalStateException(
                    "Original transfer result is incomplete"
            );
        }

        return transferRepository.findById(existing.getTransferId())
                .map(transfer -> new TransferResponse(
                        transfer.getId(),
                        transfer.getSenderId(),
                        transfer.getReceiverId(),
                        transfer.getAmount(),
                        "SUCCESS"
                ))
                .orElseThrow(() -> new IllegalStateException(
                        "Original transfer not found"
                ));
    }

    // IMPORTANT:
    // Do NOT call save() or saveAndFlush() here.
    // PostgreSQL already inserted the idempotency record.

    // 5. Load the newly inserted record as a managed entity.
    IdempotencyRecord record = idempotencyRepository
            .findByIdempotencyKey(idempotencyKey)
            .orElseThrow(() -> new IllegalStateException(
                    "Could not load reserved idempotency record"
            ));

    // 6. Load accounts
    
    
    
    Account sender = accountRepository.findByIdAndCustomerId(senderId,customerId)
            .orElseThrow(() ->
                    new IllegalArgumentException("Sender not found"));

    Account receiver = accountRepository.findByIdForUpdate(receiverId)
            .orElseThrow(() ->
                    new IllegalArgumentException("Receiver not found"));
                    
        if (sender.getStatus() != AccountStatus.ACTIVE) {
        throw new IllegalStateException(
                "Sender account is not active"
        );
        }

        if (receiver.getStatus() != AccountStatus.ACTIVE) {
        throw new IllegalStateException(
                "Receiver account is not active"
        );
        }
                    
    // 7. Check available balance
    if (sender.getBalance().compareTo(amount) < 0) {
        throw new InsufficientFundsException("Insufficient funds");
    }
    
    transferLimitService.validateTransferLimit(amount);

    // 8. Update balances
    sender.debit(amount);
    receiver.credit(amount);

    // 9. Record ledger entries
    ledgerService.recordTransfer(sender, receiver, amount);

    // 10. Save transfer
    Transfer transfer = new Transfer(
            senderId,
            receiverId,
            amount
    );

    transfer = transferRepository.save(transfer);

    // 11. Store original result reference
    record.setTransferId(transfer.getId());
    
    auditService.logSuccess(customerId, idempotencyKey, requestHash);

    return new TransferResponse(
            transfer.getId(),
            senderId,
            receiverId,
            amount,
            "SUCCESS"
    );} catch (RuntimeException exception) {

        auditService.logFailure(
                customerId,
                "TRANSFER_FAILED",
                "Reason: " + exception.getClass().getSimpleName()
        );

        throw exception;
    }
}


}