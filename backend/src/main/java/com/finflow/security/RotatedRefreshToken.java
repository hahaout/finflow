package com.finflow.security;

import com.finflow.customer.Customer;

public record RotatedRefreshToken(
        Customer customer,
        String refreshToken
) {}