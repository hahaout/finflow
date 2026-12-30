
package com.finflow.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.finflow.account.Account;
import com.finflow.account.AccountRepository;
import com.finflow.customer.Customer;
import com.finflow.customer.CustomerRepository;
import com.finflow.idempotency.IdempotencyConflictException;
import com.finflow.transaction.InsufficientFundsException;
import com.finflow.transaction.TransferResponse;
import com.finflow.transaction.TransferService;


@SpringBootTest
class TransferServiceTest {

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;
    
    @Autowired
    private CustomerRepository customerRepository;
    

    @Test
    void sameKeyAndSameRequestShouldNotExecuteTransferTwice() {

        Customer info = customerRepository.save( new Customer("linlong", "test-" + UUID.randomUUID() + "@finflow.com","abc","ROLE_USER"));
        
        // Arrange
        Account sender = accountRepository.save(
            new Account("Alice", new BigDecimal("1000.00"),info)
        );

        Account receiver = accountRepository.save(
            new Account("Bob", new BigDecimal("500.00"), info)
        );

        String key = "transfer-test-001-" + UUID.randomUUID();

        // Act
        TransferResponse first = transferService.transfer(
            info.getId(),
            sender.getId(),
            receiver.getId(),
            new BigDecimal("100.00"),
            key
        );

        TransferResponse second = transferService.transfer(
            info.getId(),
            sender.getId(),
            receiver.getId(),
            new BigDecimal("100.00"),
            key
        );

        // Assert
        assertEquals(first.transferId(), second.transferId());

        Account updatedSender = accountRepository
            .findByIdAndCustomerId(sender.getId(),info.getId())
            .orElseThrow();

        Account updatedReceiver = accountRepository
            .findByIdAndCustomerId(receiver.getId(),info.getId())
            .orElseThrow();

        assertEquals(
            0,
            new BigDecimal("900.00").compareTo(updatedSender.getBalance())
        );

        assertEquals(
            0,
            new BigDecimal("600.00").compareTo(updatedReceiver.getBalance())
        );
    }

    @Test
    void sameKeyWithDifferentAmountShouldBeRejected() {

        Customer info = customerRepository.save( new Customer("linlong", "test-" + UUID.randomUUID() + "@finflow.com","abc","ROLE_USER"));
        
        // Arrange
        Account sender = accountRepository.save(
            new Account("Charlie", new BigDecimal("1000.00"),info)
        );

        Account receiver = accountRepository.save(
            new Account("David", new BigDecimal("500.00"),info)
        );

        String key = "transfer-test-002-" + UUID.randomUUID();

        // Act: first transfer
        transferService.transfer(
            info.getId(),
            sender.getId(),
            receiver.getId(),
            new BigDecimal("100.00"),
            key
        );

        // Act and Assert: second transfer must fail
        assertThrows(
            IdempotencyConflictException.class,
            () -> transferService.transfer(
                info.getId(),
                sender.getId(),
                receiver.getId(),
                new BigDecimal("200.00"),
                key
            )
        );

        // Assert: balances remain unchanged after first transfer
        Account updatedSender = accountRepository
            .findByIdAndCustomerId(sender.getId(),info.getId())
            .orElseThrow();

        assertEquals(
            0,
            new BigDecimal("900.00").compareTo(updatedSender.getBalance())
        );
    }
    
    @Test
    void transferWithInsufficientFundsShouldFail() {
        
        Customer info = customerRepository.save( new Customer("linlong", "test-" + UUID.randomUUID() + "@finflow.com","abc","ROLE_USER"));

        Account sender = accountRepository.save(
            new Account("Alice", new BigDecimal("50.00"),info)
        );

        Account receiver = accountRepository.save(
            new Account("Bob", new BigDecimal("500.00"),info)
        );

        assertThrows(
            InsufficientFundsException.class,
            () -> transferService.transfer(
                info.getId(),
                sender.getId(),
                receiver.getId(),
                new BigDecimal("100.00"),
                "insufficient-funds-" + UUID.randomUUID()
            )
        );

        Account updatedSender = accountRepository
            .findByIdAndCustomerId(sender.getId(),info.getId())
            .orElseThrow();

        assertEquals(
            0,
            new BigDecimal("50.00").compareTo(updatedSender.getBalance())
        );
    }
    
    @Test
    void exceedingAmountShouldBeRejected(){
        Customer testCustomer = customerRepository.save(new Customer("linlong",  "test-" + UUID.randomUUID() + "@finflow.com", "123456", "ROLE_USER"));
        
        Account sender = accountRepository.save(new Account("Test",new BigDecimal("100000.00"), testCustomer));
        
        Account receiver = accountRepository.save(new Account("Test",new BigDecimal("0"), testCustomer));
        
        assertThrows(IllegalArgumentException.class,
            ()->transferService.transfer(
                testCustomer.getId(),
                sender.getId(),
                receiver.getId(), 
                new BigDecimal("10000"), 
                "exceedingAmount"));
        
        Account updatedSender = accountRepository.findByIdAndCustomerId(sender.getId(), testCustomer.getId()).orElseThrow();
        Account updatedReceiver = accountRepository.findByIdAndCustomerId(receiver.getId(), testCustomer.getId()).orElseThrow();
        
        assertEquals(0, new BigDecimal("100000.00").compareTo(updatedSender.getBalance()));
        assertEquals(0, new BigDecimal("0").compareTo(updatedReceiver.getBalance()));
    }
    
        

}
