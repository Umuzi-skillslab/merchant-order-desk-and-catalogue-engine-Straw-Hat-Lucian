package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;

/**
 * Simulated provider A: the cheaper rail for small payments.
 * It succeeds whenever it is up and fails when it is switched off.
 */
public class ProviderA extends BasePaymentProvider {

    public ProviderA() {
        super("ProviderA");
    }

    @Override
    public boolean process(Transaction transaction) {
        return isAvailable();
    }
}