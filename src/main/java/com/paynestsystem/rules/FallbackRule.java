package com.paynestsystem.rules;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.config.RoutingConfig;

// applies when the bank is supported by some provider. The engine only asks
// it after the primary rules fail. Unsupported banks never get a fallback.

public class FallbackRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public  FallbackRule(int priority, RoutingConfig config) {
        super(priority, "Fallback", null);
        this.config = config;
    }

    @Override
    public boolean matches(Transaction transaction) {
        return config.supportsBank(transaction.getBank());
    }
}
