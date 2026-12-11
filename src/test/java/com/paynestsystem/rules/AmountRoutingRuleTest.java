package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AmountRoutingRuleTest {

    private RoutingConfig config;
    private AmountRoutingRule rule;

    @BeforeEach
    void setUp() {
        config = RoutingConfig.defaults();
        rule = new AmountRoutingRule(config.getAmountRulePriority(), "ProviderA", config);
    }

    @Test
    void matchesAnAmountUnderTheLimit() {
        Transaction transaction = new Transaction(new BigDecimal("999.99"), "FNB", Instant.now());

        assertTrue(rule.matches(transaction));
    }

    @Test
    void matchesAnAmountExactlyOnTheLimit() {
        Transaction transaction = new Transaction(new BigDecimal("1000.00"), "FNB", Instant.now());

        assertTrue(rule.matches(transaction));
    }

    @Test
    void doesNotMatchAnAmountOverTheLimit() {
        Transaction transaction = new Transaction(new BigDecimal("1000.01"), "FNB", Instant.now());

        assertFalse(rule.matches(transaction));
    }

    @Test
    void changingTheLimitInTheConfigChangesTheAnswer() {
        Transaction transaction = new Transaction(new BigDecimal("1500.00"), "FNB", Instant.now());
        assertFalse(rule.matches(transaction));

        config.setSmallAmountLimit(new BigDecimal("2000.00"));

        assertTrue(rule.matches(transaction));
    }

    @Test
    void ruleReportsItsNameAndProvider() {
        assertEquals("SmallAmount:ProviderA", rule.name());
        assertEquals("ProviderA", rule.providerName());
    }
}