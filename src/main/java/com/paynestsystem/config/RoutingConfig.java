package com.paynestsystem.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.math.BigDecimal;

/**
 * Placeholder for routing configuration (Capstone 3 — load from env/file later).
 */
public class RoutingConfig {

    private List<String> providerPriority;
    private BigDecimal smallAmountLimit;
    private Map<String, Set<String>> supportedBanks;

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

    //banks this provider takes (none if the name isn't in the map)
    public Set<String> supportedBanks(String providerName) {
        return supportedBanks.getOrDefault(providerName, Set.of());
    }

    //true if this provider takes the bank (capital letters ignored)
    public boolean supports(String providerName, String bank) {
        for (String supportedBank : supportedBanks(providerName)) {
            if (supportedBank.equalsIgnoreCase(bank)) {
                return true;
            }
        }
        return false;
    }

    //true if at least one provider takes the bank
    public boolean supportsBank(String bank){
        for (String providerName : supportedBanks.keySet()) {
            if (supports(providerName, bank)) {
                return  true;
            }
        }
        return  false;
    }

    //demo numbers and bank lists, all kept here
    public static RoutingConfig defaults() {
        RoutingConfig config = new RoutingConfig();
        config.setProviderPriority(List.of("Provider A", "Provider B"));
        config.setSmallAmountLimit(new BigDecimal("1000.00"));
        config.setSupportedBanks(Map.of(
                "ProviderA", Set.of("FNB", "ABSA", "NEDBANK", "CAPITEC"),
                "ProviderB", Set.of("CAPITEC", "FNB", "STANDARD BANK")));
        return config;
    }
}


