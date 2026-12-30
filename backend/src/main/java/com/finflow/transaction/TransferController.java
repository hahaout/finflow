
package com.finflow.transaction;

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.finflow.security.CurrentCustomer;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService transferService;
    private final CurrentCustomer currentCustomer;

    // Constructor injection
    public TransferController(TransferService transferService,CurrentCustomer currentCustomer) {
        this.transferService = transferService;
        this.currentCustomer = currentCustomer;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(
        @RequestHeader("Idempotency-Key") String idempotencyKey,
        @RequestBody TransferRequest request
    ) {
        BigDecimal amount = new BigDecimal(request.amount());

        Long customerId = currentCustomer.getCustomerId();
        
        TransferResponse response = transferService.transfer(
                customerId,
                request.senderId(),
                request.receiverId(),
                amount,
                idempotencyKey
        );

        return ResponseEntity.ok(response);
    }
}
