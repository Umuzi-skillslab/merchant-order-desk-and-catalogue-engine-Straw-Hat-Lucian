package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;


public abstract class BasePaymentProvider implements PaymentProvider {

    private final String name;
    private boolean available = true;

    protected BasePaymentProvider(String name) {
        if (name == null || name.isBlank()){
            throw new IllegalArgumentException("Provider name cannot be empty");
        }
        this.name = name;
    }

    @Override
    public String getName(){
        return name;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public abstract boolean process(Transaction transaction);
}
