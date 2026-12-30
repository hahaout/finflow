package com.finflow.transfer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.finflow.account.Account;
import com.finflow.account.AccountRepository;
import com.finflow.audit.AuditLogRepository;
import com.finflow.customer.CustomerRepository;
import com.finflow.idempotency.IdempotencyRecordRepository;
import com.finflow.ledger.LedgerEntryRepository;
import com.finflow.ledger.LedgerReconciliationService;
import com.finflow.ledger.LedgerTransactionRepository;
import com.finflow.transaction.InsufficientFundsException;
import com.finflow.transaction.TransferService;
import com.finflow.customer.Customer;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.List;


import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest
class TransferServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("finflow_test")
                    .withUsername("finflow_test")
                    .withPassword("test_password");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {

        registry.add("spring.datasource.url",
                postgres::getJdbcUrl);

        registry.add("spring.datasource.username",
                postgres::getUsername);

        registry.add("spring.datasource.password",
                postgres::getPassword);
    }
    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private IdempotencyRecordRepository idempotencyRecordRepository;
    
    @Autowired
    private CustomerRepository customerRepository;
    
    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;
    
    @Autowired
    private LedgerTransactionRepository ledgerTransactionRepository;
    
    @Autowired
    private AuditLogRepository auditLogRepository;
    
    @Autowired
    private LedgerReconciliationService ledgerReconciliationService;

    
    @Test
    void applicationShouldConnectToPostgres() {
        // If Spring starts successfully, the database connection works.
    }
    
    @Test
    void insufficientFundsShouldRollbackTransaction() {

        // Arrange: create accounts
        
        Customer info = customerRepository.save( new Customer("linlong","b@example.com","abc","ROLE_USER"));
        
        Account sender = accountRepository.save(
            new Account("Alice", new BigDecimal("50.00"), info)
        );

        Account receiver = accountRepository.save(
            new Account("Bob", new BigDecimal("100.00"),info)
        );

        String key = "rollback-" + UUID.randomUUID();

        // Act + Assert: transfer must fail
        assertThrows(
            InsufficientFundsException.class,
            () -> transferService.transfer(
                info.getId(),
                sender.getId(),
                receiver.getId(),
                new BigDecimal("100.00"),
                key
            )
        );

        // Reload accounts from database
        Account updatedSender =
            accountRepository.findByIdAndCustomerId(sender.getId(),info.getId()).orElseThrow();

        Account updatedReceiver =
            accountRepository.findById(receiver.getId()).orElseThrow();

        // Assert: balances did not change
        assertEquals(
            0,
            updatedSender.getBalance().compareTo(new BigDecimal("50.00"))
        );

        assertEquals(
            0,
            updatedReceiver.getBalance().compareTo(new BigDecimal("100.00"))
        );

        // Assert: idempotency reservation rolled back
        assertTrue(
            idempotencyRecordRepository
                .findByIdempotencyKey(key)
                .isEmpty()
        );
    }
    @Test
void concurrentTransfersShouldNotOverspend() throws Exception {
    
    Customer info = customerRepository.save( new Customer("linlong","a@example.com"+ UUID.randomUUID(),"abc","ROLE_USER"));
        

    Account sender = accountRepository.save(
        new Account("Alice", new BigDecimal("100.00"),info)
    );

    Account bob = accountRepository.save(
        new Account("Bob", new BigDecimal("0.00"),info)
    );

    Account charlie = accountRepository.save(
        new Account("Charlie", new BigDecimal("0.00"),info)
    );

    ExecutorService executor = Executors.newFixedThreadPool(2);

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    try {
        Callable<Boolean> transferA = () -> {
            ready.countDown();
            start.await();

            try {
                transferService.transfer(
                    info.getId(),
                    sender.getId(),
                    bob.getId(),
                    new BigDecimal("80.00"),
                    "concurrent-A-" + UUID.randomUUID()
                );
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        };

        Callable<Boolean> transferB = () -> {
            ready.countDown();
            start.await();

            try {
                transferService.transfer(
                    info.getId(),
                    sender.getId(),
                    charlie.getId(),
                    new BigDecimal("80.00"),
                    "concurrent-B-" + UUID.randomUUID()
                );
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        };

        Future<Boolean> resultA = executor.submit(transferA);
        Future<Boolean> resultB = executor.submit(transferB);

        assertTrue(ready.await(10, TimeUnit.SECONDS));

        start.countDown();

        List<Boolean> results = List.of(
            resultA.get(20, TimeUnit.SECONDS),
            resultB.get(20, TimeUnit.SECONDS)
        );

        long successfulTransfers = results.stream()
            .filter(Boolean::booleanValue)
            .count();

        assertEquals(1, successfulTransfers);

        Account updatedSender =
            accountRepository.findByIdAndCustomerId(sender.getId(),info.getId()).orElseThrow();

        assertEquals(
            0,
            updatedSender.getBalance().compareTo(new BigDecimal("20.00"))
        );

    } finally {
        executor.shutdownNow();
    }
}

    @Test
    void auditFailureIsRecorded() {

        Customer testC = customerRepository.save(
                new Customer(
                        "ling",
                        "a@finflow.com"+ UUID.randomUUID(),
                        "123",
                        "ROLE_USER"
                )
        );

        Account sender = accountRepository.save(
                new Account("Alice", new BigDecimal("50.00"), testC)
        );

        Account receiver = accountRepository.save(
                new Account("Bob", new BigDecimal("100.00"), testC)
        );

        long entriesBefore = ledgerEntryRepository.count();
        long transactionsBefore = ledgerTransactionRepository.count();
        long auditBefore = auditLogRepository.count();

        String key = "AuditFail-" + UUID.randomUUID();

        assertThrows(
                InsufficientFundsException.class,
                () -> transferService.transfer(
                        testC.getId(),
                        sender.getId(),
                        receiver.getId(),
                        new BigDecimal("100.00"),
                        key
                )
        );

        // Reload accounts from database
        Account updatedSender =
                accountRepository.findById(sender.getId()).orElseThrow();

        Account updatedReceiver =
                accountRepository.findById(receiver.getId()).orElseThrow();

        // Verify balances were not changed
        assertEquals(
                0,
                new BigDecimal("50.00").compareTo(updatedSender.getBalance())
        );

        assertEquals(
                0,
                new BigDecimal("100.00").compareTo(updatedReceiver.getBalance())
        );

        // Verify ledger changes rolled back
        assertEquals(
                entriesBefore,
                ledgerEntryRepository.count(),
                "Ledger entries should have rolled back"
        );

        assertEquals(
                transactionsBefore,
                ledgerTransactionRepository.count(),
                "Ledger transactions should have rolled back"
        );

        // Verify independent audit transaction committed
        assertEquals(
                auditBefore + 1,
                auditLogRepository.count(),
                "Failure audit should have been committed"
        );
    }
    
    @Test
    void ledgerShouldBeBalancedAfterTransfer() {
        
        Customer testC = customerRepository.save(
                new Customer(
                        "ling",
                        "a@finflow.com"+ UUID.randomUUID(),
                        "123",
                        "ROLE_USER"
                )
        );

        Account sender = accountRepository.save(
                new Account("Alice", new BigDecimal("500.00"),testC)
        );

        Account receiver = accountRepository.save(
                new Account("Bob", new BigDecimal("100.00"),testC)
        );

        transferService.transfer(
                testC.getId(),
                sender.getId(),
                receiver.getId(),
                new BigDecimal("100.00"),
                "reconciliation-" + UUID.randomUUID()
        );

        assertTrue(
                ledgerReconciliationService.isBalanced(),
                "Ledger should have equal debits and credits"
        );
    }
}