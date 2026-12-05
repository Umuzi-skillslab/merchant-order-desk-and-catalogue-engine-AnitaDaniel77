package com.paynestsystem.risk;

import com.paynestsystem.domain.Transaction;
import java.time.Instant;

// Small history of earlier transactions, used for the velocity check.
public interface TransactionHistory {

    // Saves a transaction once it has been routed
    void record(Transaction transaction);

    // Counts saved transactions for this bank with a timestamp from 'from' up to and including 'to'
    int countForBank(String bank, Instant from, Instant to);
}