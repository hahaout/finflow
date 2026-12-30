package com.finflow.transaction;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record TransferRequest(
    @NotBlank
    Long senderId,
    
    @NotBlank
    Long receiverId,
    
    @Positive
    double amount
) {
}