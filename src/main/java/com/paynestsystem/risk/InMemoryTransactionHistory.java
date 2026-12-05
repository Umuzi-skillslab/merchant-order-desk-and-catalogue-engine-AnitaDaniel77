package com.paynestsystem.risk;

import com.paynestsystem.domain.Transaction;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Keeps history in a list in memory. Fine for the demo and tests, lost when the program stops.
public class InMemoryTransactionHistory implements TransactionHistory {

    private final List<Transaction> transactions = new ArrayList<>();

    @Override
    public void record(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction is required.");
        }
        transactions.add(transaction);
    }

    @Override
    public int countForBank(String bank, Instant from, Instant to) {
        int count = 0;
        for (Transaction transaction : transactions) {
            Instant at = transaction.getTimestamp();
            boolean sameBank = transaction.getBank().equals(bank);
            boolean insideWindow = !at.isBefore(from) && !at.isAfter(to);
            if (sameBank && insideWindow) {
                count++;
            }
        }
        return count;
    }
}