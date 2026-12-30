package com.finflow.customer;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

//In professional projects, we generally don't expose database entities directly through APIs.
public record CustomerRequest(

    
    @NotBlank
    String fullName,

    @NotBlank
    @Email
    String email,
    
    @NotBlank
    String password
) {}