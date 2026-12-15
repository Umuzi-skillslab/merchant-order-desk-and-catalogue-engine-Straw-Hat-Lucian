package com.paynestsystem.routing;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.PaymentProvider;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import com.paynestsystem.rules.AmountRoutingRule;
import com.paynestsystem.rules.BankSupportRule;
import com.paynestsystem.rules.FallbackRule;
import com.paynestsystem.rules.RoutingRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultRoutingEngineTest {

    private RoutingConfig config;
    private ProviderA providerA;
    private ProviderB providerB;
    private DefaultRoutingEngine engine;

    @BeforeEach
    void setUp() {
        config = RoutingConfig.defaults();
        providerA = new ProviderA();
        providerB = new ProviderB();

        // priorities come from the config
        List<RoutingRule> rules = List.of(
                new BankSupportRule(config.getBankRulePriority(), "ProviderA", config),
                new BankSupportRule(config.getBankRulePriority(), "ProviderB", config),
                new AmountRoutingRule(config.getAmountRulePriority(), "ProviderA", config),
                new FallbackRule(config.getFallbackRulePriority(), config));

        List<PaymentProvider> providers = List.of(providerA, providerB);
        engine = new DefaultRoutingEngine(rules, providers, config);
    }

    @Test
    void lowAmountGoesToProviderAByPriority() {
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerA, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("priority"));
    }

    @Test
    void unsupportedBankGetsNoProviderAndNoFallback() {
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "TYMEBANK", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("TYMEBANK"));
    }

    @Test
    void supportedBankWithNoQualifyingProviderUsesFallback() {
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "ABSA", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerA, decision.getSelectedProvider());
        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("Fallback"));
    }

    @Test
    void amountExactlyOnTheLimitCountsAsSmall() {
        Transaction transaction = new Transaction(new BigDecimal("1000.00"), "ABSA", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerA, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void amountJustOverTheLimitUsesFallback() {
        Transaction transaction = new Transaction(new BigDecimal("1000.01"), "ABSA", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertTrue(decision.isFallbackUsed());
    }

    @Test
    void largeFnbPaymentGoesToProviderB() {
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void providerADownMeansProviderBIsChosen() {
        providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void everyProviderDownGivesFallbackWithNoProvider() {
        providerA.setAvailable(false);
        providerB.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertTrue(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("no available provider"));
    }

    @Test
    void auditTrailListsRulesInPriorityOrder() {
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertEquals(3, decision.getAppliedRules().size());
        assertEquals("BankSupport:ProviderA matched", decision.getAppliedRules().get(0));
        assertEquals("SmallAmount:ProviderA matched", decision.getAppliedRules().get(2));
    }

    @Test
    void unsupportedBankIsRefusedEvenWhenAProviderHasNoBankRule() {
        List<RoutingRule> rules = List.of(
                new AmountRoutingRule(20, "ProviderA", config),
                new FallbackRule(90, config));
        DefaultRoutingEngine looseEngine =
                new DefaultRoutingEngine(rules, List.of(providerA, providerB), config);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "TYMEBANK", Instant.now());

        RouteDecision decision = looseEngine.route(transaction);

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("TYMEBANK"));
    }

    @Test
    void providerWithNoBankRuleCannotTakeABankItDoesNotSupport() {
        List<RoutingRule> rules = List.of(
                new BankSupportRule(config.getBankRulePriority(), "ProviderB", config),
                new AmountRoutingRule(20, "ProviderA", config));
        DefaultRoutingEngine looseEngine =
                new DefaultRoutingEngine(rules, List.of(providerA, providerB), config);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "STANDARD BANK", Instant.now());

        RouteDecision decision = looseEngine.route(transaction);

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void raisingTheSmallAmountLimitMovesAPaymentOffTheFallback() {
        config.setSmallAmountLimit(new BigDecimal("6000.00"));
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "ABSA", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerA, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void loweringTheSmallAmountLimitSendsAPaymentToProviderB() {
        config.setSmallAmountLimit(new BigDecimal("100.00"));
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerB, decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void fallbackReasonNamesTheRuleThatRejectedEachProvider() {
        Transaction transaction = new Transaction(new BigDecimal("5000.00"), "ABSA", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertTrue(decision.getReason().contains("failed SmallAmount:ProviderA"));
        assertTrue(decision.getReason().contains("does not support ABSA"));
    }

    @Test
    void changingThePrioritiesInTheConfigChangesTheAuditTrailOrder() {
        config.setRulePriorities(30, 20, 90);
        List<RoutingRule> rules = List.of(
                new BankSupportRule(config.getBankRulePriority(), "ProviderA", config),
                new BankSupportRule(config.getBankRulePriority(), "ProviderB", config),
                new AmountRoutingRule(config.getAmountRulePriority(), "ProviderA", config),
                new FallbackRule(config.getFallbackRulePriority(), config));
        DefaultRoutingEngine reorderedEngine =
                new DefaultRoutingEngine(rules, List.of(providerA, providerB), config);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = reorderedEngine.route(transaction);

        assertEquals("SmallAmount:ProviderA matched", decision.getAppliedRules().get(0));
        assertEquals("BankSupport:ProviderA matched", decision.getAppliedRules().get(1));
        assertEquals("BankSupport:ProviderB matched", decision.getAppliedRules().get(2));
    }

    @Test
    void reasonExplainsWhyTheOtherProviderWasPassedOver() {
        providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertSame(providerB, decision.getSelectedProvider());
        assertTrue(decision.getReason().contains("passed over: ProviderA (unavailable)"));
    }

    @Test
    void auditTrailRecordsAProviderThatIsDown() {
        providerA.setAvailable(false);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = engine.route(transaction);

        assertTrue(decision.getAppliedRules().contains("Availability:ProviderA unavailable"));
    }

    @Test
    void reversingProviderPriorityChangesTheTieBreakWinner() {
        config.setProviderPriority(List.of("ProviderB", "ProviderA"));
        List<RoutingRule> rules = List.of(
                new BankSupportRule(config.getBankRulePriority(), "ProviderA", config),
                new BankSupportRule(config.getBankRulePriority(), "ProviderB", config),
                new AmountRoutingRule(config.getAmountRulePriority(), "ProviderA", config),
                new FallbackRule(config.getFallbackRulePriority(), config));
        DefaultRoutingEngine reversedEngine =
                new DefaultRoutingEngine(rules, List.of(providerA, providerB), config);
        Transaction transaction = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());

        RouteDecision decision = reversedEngine.route(transaction);

        assertSame(providerB, decision.getSelectedProvider());
        assertTrue(decision.getReason().contains("selected ProviderB by priority"));
    }

}