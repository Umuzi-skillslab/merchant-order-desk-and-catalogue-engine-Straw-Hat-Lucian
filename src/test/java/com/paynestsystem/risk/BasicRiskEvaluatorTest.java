package com.paynestsystem.risk;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BasicRiskEvaluatorTest {

    // a fixed time, so "10 minutes ago" gives the same answer on every run
    private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

    private RoutingConfig config;
    private TransactionHistory history;
    private BasicRiskEvaluator evaluator;

    @BeforeEach
    void setUp() {
        config = RoutingConfig.defaults();
        history = new TransactionHistory();
        evaluator = new BasicRiskEvaluator(config, history);
    }

    @Test
    void justUnderMediumAmountIsLow() {
        Transaction transaction = new Transaction(new BigDecimal("4999.99"), "FNB", NOW);

        assertEquals(RiskLevel.LOW, evaluator.evaluate(transaction));
    }

    @Test
    void exactlyMediumAmountIsMedium() {
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "FNB", NOW);

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(transaction));
    }

    @Test
    void justUnderHighAmountIsMedium() {
        Transaction transaction = new Transaction(new BigDecimal("19999.99"), "FNB", NOW);

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(transaction));
    }

    @Test
    void exactlyHighAmountIsHigh() {
        Transaction transaction = new Transaction(new BigDecimal("20000.00"), "FNB", NOW);

        assertEquals(RiskLevel.HIGH, evaluator.evaluate(transaction));
    }

    // records an earlier R100 payment from a bank at a given time
    private void recordPast(String bank, Instant time) {
        history.record(new Transaction(new BigDecimal("100.00"), bank, time));
    }

    @Test
    void threeRecentPaymentsMoveLowToMedium() {
        for (int i = 0; i < 3; i++) {
            recordPast("FNB", NOW.minusSeconds(60));
        }
        Transaction transaction = new Transaction(new BigDecimal("100.00"), "FNB", NOW);

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(transaction));
    }

    @Test
    void twoRecentPaymentsDoNotChangeTheRisk() {
        for (int i = 0; i < 2; i++) {
            recordPast("FNB", NOW.minusSeconds(60));
        }
        Transaction transaction = new Transaction(new BigDecimal("100.00"), "FNB", NOW);

        assertEquals(RiskLevel.LOW, evaluator.evaluate(transaction));
    }

    @Test
    void threeRecentPaymentsMoveMediumToHigh() {
        for (int i = 0; i < 3; i++) {
            recordPast("FNB", NOW.minusSeconds(60));
        }
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "FNB", NOW);

        assertEquals(RiskLevel.HIGH, evaluator.evaluate(transaction));
    }

    @Test
    void highAmountStaysHighWithFrequency() {
        for (int i = 0; i < 3; i++) {
            recordPast("FNB", NOW.minusSeconds(60));
        }
        Transaction transaction = new Transaction(new BigDecimal("20000.00"), "FNB", NOW);

        assertEquals(RiskLevel.HIGH, evaluator.evaluate(transaction));
    }

    @Test
    void paymentsExactlyTenMinutesAgoStillCount() {
        for (int i = 0; i < 3; i++) {
            recordPast("FNB", NOW.minusSeconds(600));
        }
        Transaction transaction = new Transaction(new BigDecimal("100.00"), "FNB", NOW);

        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(transaction));
    }

    @Test
    void paymentsOlderThanTheWindowDoNotCount() {
        for (int i = 0; i < 3; i++) {
            recordPast("FNB", NOW.minusSeconds(601));
        }
        Transaction transaction = new Transaction(new BigDecimal("100.00"), "FNB", NOW);

        assertEquals(RiskLevel.LOW, evaluator.evaluate(transaction));
    }

    @Test
    void otherBanksDoNotCount() {
        for (int i = 0; i < 3; i++) {
            recordPast("ABSA", NOW.minusSeconds(60));
        }
        Transaction transaction = new Transaction(new BigDecimal("100.00"), "FNB", NOW);

        assertEquals(RiskLevel.LOW, evaluator.evaluate(transaction));
    }

    @Test
    void paymentsAtTheSameInstantDoNotCountThemselves() {
        for (int i = 0; i < 3; i++) {
            recordPast("FNB", NOW);
        }
        Transaction transaction = new Transaction(new BigDecimal("100.00"), "FNB", NOW);

        assertEquals(RiskLevel.LOW, evaluator.evaluate(transaction));
    }
}