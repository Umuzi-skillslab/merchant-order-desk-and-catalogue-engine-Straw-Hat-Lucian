package com.paynestsystem.rules;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.config.RoutingConfig;

// matches when the given provider supports the transaction's bank

public class BankSupportRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public BankSupportRule(int priority, String providerName, RoutingConfig config) {
        super(priority, "BankSupport:" + providerName, providerName);
        this.config = config;
    }

    @Override
    public boolean matches(Transaction transaction) {
        return config.supports(providerName(), transaction.getBank());
    }
}
