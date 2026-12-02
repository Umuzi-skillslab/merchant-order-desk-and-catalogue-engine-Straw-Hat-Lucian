package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;

// Simulated provider B, takes the bigger payments.
// Succeeds while it is up, fails while it is switched off.

public class ProviderB extends BasePaymentProvider {
    public ProviderB(){
        super("ProviderB");
    }

    @Override
    public boolean process(Transaction transaction) {
        return isAvailable();
    }
}
