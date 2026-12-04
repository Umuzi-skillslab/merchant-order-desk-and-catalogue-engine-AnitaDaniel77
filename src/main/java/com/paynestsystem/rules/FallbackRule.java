package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;

// Fallback rule: used only after every primary rule failed, if the fallback provider supports the bank.
public class FallbackRule extends AbstractRoutingRule {

    public static final String ID = "FALLBACK";
    public static final int PRIORITY = 100; // always checked last

    public FallbackRule(RoutingConfig config) {
        super(ID, PRIORITY, RuleType.FALLBACK, config.getFallbackProvider(), config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        return config.supportsBank(targetProvider(), transaction.getBank());
    }

    @Override
    public String description() {
        return "no primary provider qualified, fall back to " + targetProvider();
    }
}