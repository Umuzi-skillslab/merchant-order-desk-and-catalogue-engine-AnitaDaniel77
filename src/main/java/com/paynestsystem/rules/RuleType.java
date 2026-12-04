package com.paynestsystem.rules;

// The three stages a rule can belong to, checked by the engine in this order.
public enum RuleType {
    GATE, // must pass first, or nothing else runs
    PRIMARY, // normal choice of provider
    FALLBACK // used only when no primary provider qualifies
}