package com.paynestsystem.routing;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.PaymentProvider;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import com.paynestsystem.risk.BasicRiskEvaluator;
import com.paynestsystem.risk.RiskLevel;
import com.paynestsystem.risk.TransactionHistory;
import com.paynestsystem.rules.AmountRoutingRule;
import com.paynestsystem.rules.BankSupportRule;
import com.paynestsystem.rules.FallbackRule;
import com.paynestsystem.rules.RoutingRule;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class RoutingDemo {

    public static void main(String[] args) {
        RoutingConfig config = RoutingConfig.defaults();

        ProviderA providerA = new ProviderA();
        ProviderB providerB = new ProviderB();
        List<PaymentProvider> providers = List.of(providerA, providerB);

        // priorities come from the config
        List<RoutingRule> rules = List.of(
                new BankSupportRule(config.getBankRulePriority(), "ProviderA", config),
                new BankSupportRule(config.getBankRulePriority(), "ProviderB", config),
                new AmountRoutingRule(config.getAmountRulePriority(), "ProviderA", config),
                new FallbackRule(config.getFallbackRulePriority(), config));

        DefaultRoutingEngine engine = new DefaultRoutingEngine(rules, providers, config);
        TransactionHistory history = new TransactionHistory();
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator(config, history);
        DecisionLogger logger = new DecisionLogger();


        // the three scenarios from the brief: low amount, unsupported bank, fallback
        List<Transaction> scenarios = List.of(
                new Transaction(new BigDecimal("500.00"), "FNB", Instant.now()),
                new Transaction(new BigDecimal("500.00"), "TYMEBANK", Instant.now()),
                new Transaction(new BigDecimal("5000.00"), "ABSA", Instant.now()));

        for (Transaction transaction : scenarios) {
            RouteDecision decision = engine.route(transaction);
            RiskLevel risk = evaluator.evaluate(transaction);
            logger.log(transaction, decision, risk);
            history.record(transaction);
        }


        // provider A goes down, so a small FNB payment has to go to B
        providerA.setAvailable(false);
        Transaction whileADown = new Transaction(new BigDecimal("500.00"), "FNB", Instant.now());
        RouteDecision downDecision = engine.route(whileADown);
        logger.log(whileADown, downDecision, evaluator.evaluate(whileADown));
        history.record(whileADown);
    }
}