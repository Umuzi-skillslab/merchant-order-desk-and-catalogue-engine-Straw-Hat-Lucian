package com.paynestsystem.routing;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.PaymentProvider;
import com.paynestsystem.rules.RoutingRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// picks a provider for a transaction. Rules run lowest priority number first.
// A provider qualifies if its rules match, it supports the bank and it is up.
public class DefaultRoutingEngine implements RoutingEngine {

    private final List<RoutingRule> rules;
    private final Map<String, PaymentProvider> providersByName = new LinkedHashMap<>();
    private final RoutingConfig config;

    public DefaultRoutingEngine(List<RoutingRule> rules, List<PaymentProvider> providers, RoutingConfig config) {
        if (config == null || config.getProviderPriority() == null) {
            throw new IllegalArgumentException("RoutingConfig and provider priority list are required");
        }
        for (PaymentProvider provider : providers) {
            if (!config.getProviderPriority().contains(provider.getName())) {
                throw new IllegalArgumentException("Provider missing from priority list: " + provider.getName());
            }
            providersByName.put(provider.getName(), provider);
        }

        this.rules = new ArrayList<>(rules);
        this.rules.sort(Comparator.comparingInt(RoutingRule::priority));
        this.config = config;
    }

    @Override
    public RouteDecision route(Transaction transaction) {
        String bank = transaction.getBank();
        List<String> trail = new ArrayList<>();
        Set<String> evaluatedProviders = new HashSet<>();
        Set<String> failedProviders = new HashSet<>();
        Map<String, String> failedRuleNames = new LinkedHashMap<>();


        // run the provider rules in order and write each result in the trail
        for (RoutingRule rule : rules) {
            if (rule.providerName() == null) {
                continue;
            }
            boolean matched = rule.matches(transaction);
            trail.add(rule.name() + (matched ? " matched" : " did not match"));
            evaluatedProviders.add(rule.providerName());
            if (!matched) {
                failedProviders.add(rule.providerName());
                failedRuleNames.putIfAbsent(rule.providerName(), rule.name());
            }
        }

        // nobody supports this bank, so nothing is chosen and there is no fallback
        if (!config.supportsBank(bank)) {
            return new RouteDecision(null, "Unsupported bank: " + bank, trail, false);
        }

        List<String> qualified = new ArrayList<>();
        List<String> rejectionNotes = new ArrayList<>();

        for (PaymentProvider provider : providersByName.values()) {
            String name = provider.getName();
            if (!evaluatedProviders.contains(name)) {
                rejectionNotes.add(name + " (no rules)");
            } else if (!config.supports(name, bank)) {
                rejectionNotes.add(name + " (does not support " + bank + ")");
            } else if (failedProviders.contains(name)) {
                rejectionNotes.add(name + " (failed " + failedRuleNames.get(name) + ")");
            } else if (!provider.isAvailable()) {
                rejectionNotes.add(name + " (unavailable)");
                trail.add("Availability:" + name + " unavailable");
            } else {
                qualified.add(name);
            }
        }

        if (!qualified.isEmpty()) {
            PaymentProvider chosen = pickByPriority(qualified);
            String reason = qualified.size() == 1
                    ? chosen.getName() + " was the only provider that qualified"
                    + (rejectionNotes.isEmpty() ? "" : "; passed over: " + String.join(", ", rejectionNotes))
                    : "Matched " + String.join(", ", qualified) + "; selected " + chosen.getName() + " by priority";
            return new RouteDecision(chosen, reason, trail, false);
        }

        // nobody qualified, so only now do we ask the fallback rule
        boolean fallbackRuleMatched = false;
        for (RoutingRule rule : rules) {
            if (rule.providerName() == null) {
                boolean matched = rule.matches(transaction);
                trail.add(rule.name() + (matched ? " matched" : " did not match"));
                fallbackRuleMatched |= matched;
            }
        }

        String failureSummary = String.join(", ", rejectionNotes);
        if (!fallbackRuleMatched) {
            return new RouteDecision(null,
                    "No provider qualified (" + failureSummary + ") and no fallback rule matched for " + bank,
                    trail, false);
        }

        List<String> fallbackCandidates = new ArrayList<>();
        for (PaymentProvider provider : providersByName.values()) {
            if (provider.isAvailable() && config.supports(provider.getName(), bank)) {
                fallbackCandidates.add(provider.getName());
            }
        }

        if (fallbackCandidates.isEmpty()) {
            return new RouteDecision(null,
                    "Fallback triggered (" + failureSummary + "), but no available provider supports " + bank,
                    trail, true);
        }

        PaymentProvider fallback = pickByPriority(fallbackCandidates);
        return new RouteDecision(fallback,
                "Fallback to " + fallback.getName() + " (" + failureSummary + ")",
                trail, true);
    }

    private PaymentProvider pickByPriority(List<String> candidateNames) {
        for (String name : config.getProviderPriority()) {
            if (candidateNames.contains(name)) {
                return providersByName.get(name);
            }
        }
        throw new IllegalStateException("No matching provider found in priority list: " + candidateNames);
    }
}
