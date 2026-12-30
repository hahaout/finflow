package com.finflow.idempotency;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class TransferFingerprint {

    public static String create(
            Long senderId,
            Long receiverId,
            BigDecimal amount
    ) {
        String normalizedAmount =
                amount.stripTrailingZeros().toPlainString();

        String data = senderId + ":" +
                receiverId + ":" +
                normalizedAmount;

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    data.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}