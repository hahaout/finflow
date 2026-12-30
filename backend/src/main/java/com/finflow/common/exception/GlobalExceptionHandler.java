package com.finflow.common.exception;

import com.finflow.customer.CustomerNotFoundException;
import com.finflow.customer.DuplicateEmailException;
import com.finflow.transaction.InsufficientFundsException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(CustomerNotFoundException.class)
        public ResponseEntity<Map<String, Object>> handleNotFound(
            CustomerNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorBody(404, exception.getMessage()));
        }

        @ExceptionHandler(DuplicateEmailException.class)
        public ResponseEntity<Map<String, Object>> handleDuplicateEmail(
                DuplicateEmailException exception) {

                return ResponseEntity
                        .status(HttpStatus.CONFLICT)
                        .body(errorBody(409, exception.getMessage()));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<Map<String, Object>> handleValidation(
                MethodArgumentNotValidException exception) {

                String message = exception.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage())
                        .findFirst()
                        .orElse("Invalid request");

                return ResponseEntity
                        .badRequest()
                        .body(errorBody(400, message));
        }
        
        @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
        public ResponseEntity<Map<String, Object>> handleOptimisticLock(
                ObjectOptimisticLockingFailureException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorBody(
                        409,
                        "Account was modified by another transaction. Please retry."
                ));
        }
        
        @ExceptionHandler(InsufficientFundsException.class)
        public ResponseEntity<Map<String,Object>> handleInsufficientFuns(
                InsufficientFundsException exception
        ){
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                        errorBody(409, "Insufficient Funds")
                );
        }

    private Map<String, Object> errorBody(int status, String message) {
        return Map.of(
                "timestamp", Instant.now().toString(),
                "status", status,
                "error", message
        );
    }
}