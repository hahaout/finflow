package com.finflow.ledger;

import java.math.BigDecimal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository
        extends JpaRepository<LedgerEntry, Long> {
        @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM LedgerEntry e
        WHERE e.type = :type
        """)
        BigDecimal getTotalByType(
                @Param("type") LedgerEntryType type
);
}