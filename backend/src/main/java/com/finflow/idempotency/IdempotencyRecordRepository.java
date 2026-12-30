package com.finflow.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IdempotencyRecordRepository
        extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord> findByIdempotencyKey(
            String idempotencyKey
    );
    
        @Modifying
        @Query(value = """
        INSERT INTO idempotency_records (
                idempotency_key,
                request_hash,
                created_at
        )
        VALUES (
                :key,
                :hash,
                CURRENT_TIMESTAMP
        )
        ON CONFLICT (idempotency_key)
        DO NOTHING
        """, nativeQuery = true)
        int insertIfAbsent(
                @Param("key") String key,
                @Param("hash") String hash
        );
}