package com.finflow.customer;

public record CustomerResponse(
    Long id,
    String fullName,
    String email
) {}