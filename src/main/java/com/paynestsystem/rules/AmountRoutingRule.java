package com.paynestsystem.rules;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.config.RoutingConfig;

// matches when the amount is within the small-payment limit in the config

public class AmountRoutingRule extends AbstractRoutingRule {

    private final RoutingConfig config;

    public AmountRoutingRule(int priority,String providerName,RoutingConfig config) {
        super(priority, "SmallAmount:" + providerName, providerName);
        this.config = config;
    }
    @Override
    public boolean matches(Transaction transaction) {
        return transaction.getAmount().compareTo(config.getSmallAmountLimit()) <=0 ;
    }
}
