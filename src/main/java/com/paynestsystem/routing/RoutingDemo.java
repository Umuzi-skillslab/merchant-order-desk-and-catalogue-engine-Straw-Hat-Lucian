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

        List<PaymentProvider> providers = List.of(new ProviderA(), new ProviderB());

        // bank rules run first (10), then the amount rule (20), fallback last (90)
        List<RoutingRule> rules = List.of(
                new BankSupportRule(10, "ProviderA", config),
                new BankSupportRule(10, "ProviderB", config),
                new AmountRoutingRule(20, "ProviderA", config),
                new FallbackRule(90, config));

        DefaultRoutingEngine engine = new DefaultRoutingEngine(rules, providers, config);
        TransactionHistory history = new TransactionHistory();
        BasicRiskEvaluator evaluator = new BasicRiskEvaluator(config, history);
        DecisionLogger logger = new DecisionLogger();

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
    }
}