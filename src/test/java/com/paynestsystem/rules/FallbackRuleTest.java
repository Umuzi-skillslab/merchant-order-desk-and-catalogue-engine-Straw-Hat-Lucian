package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FallbackRuleTest {

    private FallbackRule rule;

    @BeforeEach
    void setUp() {
        RoutingConfig config = RoutingConfig.defaults();
        rule = new FallbackRule(config.getFallbackRulePriority(), config);
    }

    private Transaction from(String bank) {
        return new Transaction(new BigDecimal("500.00"), bank, Instant.now());
    }

    @Test
    void appliesWhenAProviderSupportsTheBank() {
        assertTrue(rule.matches(from("ABSA")));
    }

    @Test
    void neverAppliesToABankNoProviderSupports() {
        assertFalse(rule.matches(from("TYMEBANK")));
    }

    @Test
    void ignoresCapitalLettersInTheBankName() {
        assertTrue(rule.matches(from("capitec")));
    }

    @Test
    void isNotAboutOneProvider() {
        assertEquals("Fallback", rule.name());
        assertNull(rule.providerName());
    }
}