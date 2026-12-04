package com.paynestsystem.rules;

import com.paynestsystem.domain.Transaction;

// a rule the engine checks to decide whether a provider fits a transaction
public interface RoutingRule {

    // true if this rule applies to the transaction
    boolean matches(Transaction transaction);

    // lower numbers run first
    int priority();

    // name shown in the audit trail
    String name();

    // the provider this rule is about (null for the fallback rule)
    String providerName();
}