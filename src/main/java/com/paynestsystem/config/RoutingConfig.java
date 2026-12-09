package com.paynestsystem.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Holds all routing and risk thresholds so nothing is hardcoded in the rules.

public class RoutingConfig {

    private List<String> providerPriority;
    private BigDecimal smallAmountLimit;
    private Map<String, Set<String>> supportedBanks;
    private BigDecimal mediumRiskAmount;
    private BigDecimal highRiskAmount;
    private Duration velocityWindow;
    private int velocityLimit;
    private int bankRulePriority;
    private int amountRulePriority;
    private int fallbackRulePriority;

    public RoutingConfig() {
        this.supportedBanks = new HashMap<>();
    }

    public List<String> getProviderPriority() {
        return providerPriority;
    }

    public void setProviderPriority(List<String> providerPriority) {
        this.providerPriority = providerPriority;
    }

    public BigDecimal getSmallAmountLimit() {
        return smallAmountLimit;
    }

    public void setSmallAmountLimit(BigDecimal smallAmountLimit) {
        if (smallAmountLimit == null || smallAmountLimit.signum() <= 0) {
            throw new IllegalArgumentException("Small amount limit must be greater than 0");
        }
        this.smallAmountLimit = smallAmountLimit;
    }

    public void setSupportedBanks(Map<String, Set<String>> supportedBanks) {
        this.supportedBanks = supportedBanks != null ? new HashMap<>(supportedBanks) : new HashMap<>();
    }

    // banks this provider takes (none if the name isn't in the map)
    public Set<String> supportedBanks(String providerName) {
        return supportedBanks.getOrDefault(providerName, Set.of());
    }

    // true if this provider takes the bank (capital letters ignored)
    public boolean supports(String providerName, String bank) {
        for (String supportedBank : supportedBanks(providerName)) {
            if (supportedBank.equalsIgnoreCase(bank)) {
                return true;
            }
        }
        return false;
    }

    // true if at least one provider takes the bank
    public boolean supportsBank(String bank) {
        for (String providerName : supportedBanks.keySet()) {
            if (supports(providerName, bank)) {
                return true;
            }
        }
        return false;
    }

    // amounts where risk steps up: medium from the first, high from the second
    public void setRiskAmounts(BigDecimal medium, BigDecimal high) {
        if (medium == null || high == null || medium.signum() <= 0 || high.compareTo(medium) <= 0) {
            throw new IllegalArgumentException("Risk amounts must be positive and high must be above medium");
        }
        this.mediumRiskAmount = medium;
        this.highRiskAmount = high;
    }

    // how many payments from one bank inside the window push the risk up a step
    public void setVelocity(Duration window, int limit) {
        if (window == null || window.isZero() || window.isNegative() || limit <= 0) {
            throw new IllegalArgumentException("Velocity window and limit must be positive");
        }
        this.velocityWindow = window;
        this.velocityLimit = limit;
    }

    public BigDecimal getMediumRiskAmount() {
        return mediumRiskAmount;
    }

    public BigDecimal getHighRiskAmount() {
        return highRiskAmount;
    }

    public Duration getVelocityWindow() {
        return velocityWindow;
    }

    public int getVelocityLimit() {
        return velocityLimit;
    }

    // lower numbers run first (only asks for fallback rule if no one qualifies)
    public void setRulePriorities(int bank, int amount, int fallback){
        this.bankRulePriority = bank;
        this.amountRulePriority = amount;
        this.fallbackRulePriority = fallback;
    }

    public int getBankRulePriority() {
        return bankRulePriority;
    }
    public  int getAmountRulePriority() {
        return  amountRulePriority;
    }
    public  int getFallbackRulePriority() {
        return  fallbackRulePriority;
    }

    // demo numbers and bank lists, all kept here
    public static RoutingConfig defaults() {
        RoutingConfig config = new RoutingConfig();
        config.setProviderPriority(List.of("ProviderA", "ProviderB"));
        config.setSmallAmountLimit(new BigDecimal("1000.00"));
        config.setSupportedBanks(Map.of(
                "ProviderA", Set.of("FNB", "ABSA", "NEDBANK", "CAPITEC"),
                "ProviderB", Set.of("CAPITEC", "FNB", "STANDARD BANK")));
        config.setRiskAmounts(new BigDecimal("5000.00"), new BigDecimal("20000.00"));
        config.setVelocity(Duration.ofMinutes(10), 3);
        config.setRulePriorities(10, 20, 90);
        return config;
    }
}