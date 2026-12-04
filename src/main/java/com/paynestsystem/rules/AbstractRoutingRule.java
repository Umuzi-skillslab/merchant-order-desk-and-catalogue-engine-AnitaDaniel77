package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;

// Shared wiring for every rule: id, priority, type, target and the config it reads from.
public abstract class AbstractRoutingRule implements RoutingRule {

    private final String id;
    private final int priority;
    private final RuleType type;
    private final String targetProvider;
    protected final RoutingConfig config; // rules read their thresholds from here

    protected AbstractRoutingRule(String id, int priority, RuleType type, String targetProvider,
            RoutingConfig config) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Rule id is required.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Rule type is required.");
        }
        if (config == null) {
            throw new IllegalArgumentException("Routing config is required.");
        }
        this.id = id;
        this.priority = priority;
        this.type = type;
        this.targetProvider = targetProvider;
        this.config = config;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public int priority() {
        return priority;
    }

    @Override
    public RuleType type() {
        return type;
    }

    @Override
    public String targetProvider() {
        return targetProvider;
    }

    @Override
    public String toString() {
        return id + "(priority " + priority + ")";
    }
}