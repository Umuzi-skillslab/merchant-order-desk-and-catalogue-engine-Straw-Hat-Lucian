package com.paynestsystem.rules;

/**
 * Optional base for routing rules — shared priority wiring only (Capstone 3 skeleton).
 */
public abstract class AbstractRoutingRule implements RoutingRule {

    protected final int priority;
    private final String name;
    private final String providerName;

    protected AbstractRoutingRule(int priority, String name, String providerName) {

        this.priority = priority;
        this.name = name;
        this.providerName = providerName;
    }

    @Override
    public String name() {
        return name;
    }
    @Override
    public String providerName() {
        return providerName;
    }

    @Override
    public int priority() {
        return priority;
    }
}
