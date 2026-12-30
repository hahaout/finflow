package com.finflow.transaction;

import java.math.BigDecimal;

public record TransferResponse(
        Long transferId,
        Long senderId,
        Long receiverId,
        BigDecimal amount,
        String status
) {}