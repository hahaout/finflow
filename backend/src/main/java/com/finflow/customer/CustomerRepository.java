package com.finflow.customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/*
 * 
 * By extending JpaRepository, you already get:
Method	Purpose
findAll()	Get all customers
findById(id)	Find customer by ID
save(customer)	Insert or update
deleteById(id)	Delete customer
existsByEmail(email)	Check whether email exists
The last method is automatically implemented by Spring Data JPA based on its method name.
 */

public interface CustomerRepository
        extends JpaRepository<Customer, Long> {

    boolean existsByEmail(String email);
    
    Optional<Customer> findByEmail(String email);

}