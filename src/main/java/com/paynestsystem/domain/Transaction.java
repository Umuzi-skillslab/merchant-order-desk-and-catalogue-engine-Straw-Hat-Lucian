package com.paynestsystem.domain;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a payment transaction for routing and risk evaluation (Capstone 3).
 */
public class Transaction {

    private final BigDecimal amount;
    private final String bank;
    private final Instant timestamp;

    public Transaction(BigDecimal amount, String bank, Instant timestamp) {
        if (amount == null || amount.signum() <= 0){
            throw  new IllegalArgumentException("Amount must be greater than 0 ");
        }
        if (bank == null || bank.isBlank()){
            throw   new IllegalArgumentException("Bank cannot be empty ");
        }
        if (timestamp == null){
            throw   new IllegalArgumentException("Timestamp cannot be null");
        }
        this.amount = amount;
        this.bank = bank;
        this.timestamp = timestamp;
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
}
