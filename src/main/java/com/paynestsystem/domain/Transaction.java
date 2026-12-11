package com.paynestsystem.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;

// One payment attempt that the engine routes and risk-scores: how much, which bank, and when.
public final class Transaction {

    private final BigDecimal amount; // exact money, never double
    private final String bank; // bank identifier, stored in capitals, e.g. CAPITEC
    private final Instant timestamp; // the moment the attempt was made

    public Transaction(BigDecimal amount, String bank, Instant timestamp) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount is required.");
        }
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP); // round to cents first
        if (rounded.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be at least R0.01 after rounding to cents.");
        }
        if (bank == null || bank.isBlank()) {
            throw new IllegalArgumentException("Bank is required.");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("Timestamp is required.");
        }
        this.amount = rounded; // always two decimals, like cents
        this.bank = bank.trim().toUpperCase(Locale.ROOT); // " capitec " and "CAPITEC" mean the same bank
        this.timestamp = timestamp;
    }

    // Boundary helper: a double from outside becomes exact money once, right here
    public static Transaction fromDouble(double amount, String bank, Instant timestamp) {
        return new Transaction(BigDecimal.valueOf(amount), bank, timestamp);
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getBank() {
        return bank;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return "Transaction[amount=R" + amount.toPlainString() + ", bank=" + bank + ", at=" + timestamp + "]";
    }
}