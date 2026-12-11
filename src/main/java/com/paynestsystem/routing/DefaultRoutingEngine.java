package com.paynestsystem.routing;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.PaymentProvider;
import com.paynestsystem.rules.RoutingRule;
import com.paynestsystem.rules.RuleType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Runs the rules in priority order (gate, then primary, then fallback) and picks a provider by name.
public class DefaultRoutingEngine implements RoutingEngine {

    public static final String MATCH = "match";
    public static final String NO_MATCH = "no-match";
    public static final String SKIPPED = "skipped";

    private final List<RoutingRule> rules; // sorted once, in the order they will run
    private final Map<String, PaymentProvider> providers; // provider name -> provider

    public DefaultRoutingEngine(List<RoutingRule> rules, List<PaymentProvider> providers) {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("At least one routing rule is required.");
        }
        if (providers == null || providers.isEmpty()) {
            throw new IllegalArgumentException("At least one provider is required.");
        }
        this.rules = new ArrayList<>(rules);
        this.rules.sort((first, second) -> compareRules(first, second));

        this.providers = new HashMap<>();
        for (PaymentProvider provider : providers) {
            if (this.providers.containsKey(provider.name())) {
                throw new IllegalArgumentException("Duplicate provider name: " + provider.name());
            }
            this.providers.put(provider.name(), provider);
        }
    }

    // Lower priority number first; on a tie, rule id in alphabetical order
    static int compareRules(RoutingRule first, RoutingRule second) {
        if (first.priority() != second.priority()) {
            return Integer.compare(first.priority(), second.priority());
        }
        return first.id().compareTo(second.id());
    }

    @Override
    public RouteDecision route(Transaction transaction) {
        String bank = transaction.getBank();
        List<String> trail = new ArrayList<>(); // every rule id with its outcome, in order
        List<String> problems = new ArrayList<>(); // why primary providers could not be used

        // Stage 1: gate rules. One failure ends routing with no provider and no fallback.
        for (RoutingRule rule : rules) {
            if (rule.type() != RuleType.GATE) {
                continue;
            }
            if (!rule.matches(transaction)) {
                trail.add(rule.id() + "=" + NO_MATCH);
                return new RouteDecision(null,
                        "Bank " + bank + " is not supported: " + rule.description(), trail, false);
            }
            trail.add(rule.id() + "=" + MATCH);
        }

        // Stage 2: primary rules. The first rule that matches with a usable provider wins.
        for (RoutingRule rule : rules) {
            if (rule.type() != RuleType.PRIMARY) {
                continue;
            }
            if (!rule.matches(transaction)) {
                trail.add(rule.id() + "=" + NO_MATCH);
                continue;
            }
            String problem = whyNotUsable(rule.targetProvider(), bank);
            if (problem != null) {
                trail.add(rule.id() + "=" + SKIPPED);
                problems.add(problem);
                continue;
            }
                       trail.add(rule.id() + "=" + MATCH);
            String reason = rule.description();
            if (!problems.isEmpty()) {
                reason = reason + " (skipped earlier: " + String.join("; ", problems) + ")"; // keep the earlier skip in the record
            }
            return new RouteDecision(providers.get(rule.targetProvider()), reason, trail, false);
        }
        if (problems.isEmpty()) {
            problems.add("no primary rule matched");
        }

        // Stage 3: fallback rules. Only reached when the bank is supported but no primary qualified.
        for (RoutingRule rule : rules) {
            if (rule.type() != RuleType.FALLBACK) {
                continue;
            }
            if (!rule.matches(transaction)) {
                trail.add(rule.id() + "=" + NO_MATCH);
                problems.add(rule.targetProvider() + " does not support " + bank);
                continue;
            }
            String problem = whyNotUsable(rule.targetProvider(), bank);
            if (problem != null) {
                trail.add(rule.id() + "=" + SKIPPED);
                problems.add(problem);
                continue;
            }
            trail.add(rule.id() + "=" + MATCH);
            return new RouteDecision(providers.get(rule.targetProvider()),
                    "Fallback to " + rule.targetProvider() + " because " + String.join("; ", problems),
                    trail, true);
        }

        // Nothing could take the payment
        return new RouteDecision(null, "No provider available: " + String.join("; ", problems), trail, false);
    }

    // Returns null when the provider can be used, otherwise a readable reason
    private String whyNotUsable(String providerName, String bank) {
        PaymentProvider provider = providers.get(providerName);
        if (provider == null) {
            return providerName + " is not registered";
        }
        if (!provider.supportsBank(bank)) {
            return providerName + " does not support " + bank;
        }
        if (!provider.isAvailable()) {
            return providerName + " is unavailable";
        }
        return null;
    }
}