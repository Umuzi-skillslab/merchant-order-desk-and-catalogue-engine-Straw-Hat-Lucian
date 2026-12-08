package com.paynestsystem.routing;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.risk.RiskLevel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DecisionLoggerTest {

    @Test
    void logLineIncludesTheTransactionTimeAndTheOutcome() {
        Instant time = Instant.parse("2026-12-04T10:00:00Z");
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "TYMEBANK", time);
        RouteDecision decision = new RouteDecision(null, "Unsupported bank: TYMEBANK",
                List.of("BankSupport:ProviderA did not match"), false);

        String line = new DecisionLogger().format(transaction, decision, RiskLevel.LOW);

        assertTrue(line.contains("time=2026-12-04T10:00:00Z"));
        assertTrue(line.contains("bank=TYMEBANK"));
        assertTrue(line.contains("provider=none"));
        assertTrue(line.contains("fallback=false"));
    }
}