package com.paynestsystem.risk;

import com.paynestsystem.domain.Transaction;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// remembers past payments so the evaluator can count how often a bank was used
public class TransactionHistory {

    private final List<Transaction> past = new ArrayList<>();

    public void record(Transaction transaction) {
        past.add(transaction);
    }

    // payments from this bank in the window that ends just before the given time
    public int countRecent(String bank, Instant before, Duration window) {
        Instant start = before.minus(window);
        int count = 0;
        for (Transaction transaction : past) {
            boolean sameBank = transaction.getBank().equalsIgnoreCase(bank);
            boolean inWindow = !transaction.getTimestamp().isBefore(start)
                    && transaction.getTimestamp().isBefore(before);
            if (sameBank && inWindow) {
                count++;
            }
        }
        return count;
    }
}