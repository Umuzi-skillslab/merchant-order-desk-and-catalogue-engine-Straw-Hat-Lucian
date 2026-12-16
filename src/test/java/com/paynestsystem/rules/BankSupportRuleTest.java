package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class BankSupportRuleTest {

    private BankSupportRule ruleA;

    @BeforeEach
    void setUp() {
        RoutingConfig config = RoutingConfig.defaults();
        ruleA = new BankSupportRule(config.getBankRulePriority(), "ProviderA", config);
    }

    private Transaction from(String bank) {
        return new Transaction(new BigDecimal("500.00"), bank, Instant.now());
    }

    @Test
    void matchesABankTheProviderSupports() {
        assertTrue(ruleA.matches(from("ABSA")));
    }

    @Test
    void doesNotMatchABankTheProviderDoesNotSupport() {
        assertFalse(ruleA.matches(from("STANDARD BANK")));
    }

    @Test
    void ignoresCapitalLettersInTheBankName() {
        assertTrue(ruleA.matches(from("fnb")));
    }

    @Test
    void reportsItsNameAndProvider() {
        assertEquals("BankSupport:ProviderA", ruleA.name());
        assertEquals("ProviderA", ruleA.providerName());
    }
}