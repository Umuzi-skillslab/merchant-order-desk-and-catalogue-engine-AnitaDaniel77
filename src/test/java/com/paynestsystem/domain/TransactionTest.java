package com.paynestsystem.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TransactionTest {

    private static final Instant NOW = Instant.parse("2026-12-04T08:00:00Z"); // fixed time, so tests never change

    @Test
    void amountIsKeptAsExactMoneyWithTwoDecimals() {
        Transaction tx = new Transaction(new BigDecimal("250.5"), "CAPITEC", NOW);
        assertEquals(new BigDecimal("250.50"), tx.getAmount());
    }

    @Test
    void doubleIsConvertedOnceAtTheBoundary() {
        Transaction tx = Transaction.fromDouble(0.1 + 0.2, "FNB", NOW); // 0.30000000000000004 as a double
        assertEquals(new BigDecimal("0.30"), tx.getAmount());
    }

    @Test
    void bankIsTrimmedAndStoredInCapitals() {
        Transaction tx = new Transaction(new BigDecimal("100.00"), "  capitec ", NOW);
        assertEquals("CAPITEC", tx.getBank());
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Transaction(BigDecimal.ZERO, "FNB", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(new BigDecimal("-5"), "FNB", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(null, "FNB", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(BigDecimal.TEN, " ", NOW));
        assertThrows(IllegalArgumentException.class, () -> new Transaction(BigDecimal.TEN, "FNB", null));
    }

    @Test
    void amountThatRoundsToZeroCentsIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Transaction(new BigDecimal("0.004"), "FNB", NOW));
        Transaction smallest = new Transaction(new BigDecimal("0.005"), "FNB", NOW);
        assertEquals(new BigDecimal("0.01"), smallest.getAmount());
    }
}