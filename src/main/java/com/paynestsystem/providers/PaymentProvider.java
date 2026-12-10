package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;

public interface PaymentProvider {

    // try to process the transaction; true if it worked (simulated: works while the provider is up)
    boolean process(Transaction transaction);

    // true if this provider is up
    boolean isAvailable();

    //name used in rule name and audit trail
    String getName();
}
