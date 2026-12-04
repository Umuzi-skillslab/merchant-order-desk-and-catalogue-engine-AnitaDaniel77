package com.paynestsystem.rules;

import com.paynestsystem.domain.Transaction;

// One routing rule: it looks at a transaction and says yes or no. The engine picks the provider.
public interface RoutingRule {

    // Short unique id shown in the decision and the log, e.g. SMALL_AMOUNT
    String id();

    // Lower number runs first
    int priority();

    // GATE, PRIMARY or FALLBACK
    RuleType type();

    // Provider this rule points to, or null for a gate rule
    String targetProvider();

    // Plain sentence explaining what the rule checks
    String description();

    // True when the rule applies to this transaction
    boolean matches(Transaction transaction);
}