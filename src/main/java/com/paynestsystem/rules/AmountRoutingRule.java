package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;

// Primary rule on amount: small payments go to Provider B, larger ones to Provider A.
public class AmountRoutingRule extends AbstractRoutingRule {

    public static final String SMALL_ID = "SMALL_AMOUNT";
    public static final String LARGE_ID = "LARGE_AMOUNT";
    public static final int SMALL_PRIORITY = 10;
    public static final int LARGE_PRIORITY = 20;

    private final boolean upToLimit; // true: amount <= limit, false: amount > limit

    private AmountRoutingRule(String id, int priority, String targetProvider, boolean upToLimit,
            RoutingConfig config) {
        super(id, priority, RuleType.PRIMARY, targetProvider, config);
        this.upToLimit = upToLimit;
    }

    // Amount up to and including the small payment limit goes to Provider B
    public static AmountRoutingRule smallPayments(RoutingConfig config) {
        return new AmountRoutingRule(SMALL_ID, SMALL_PRIORITY, ProviderB.NAME, true, config);
    }

    // Amount above the small payment limit goes to Provider A
    public static AmountRoutingRule largePayments(RoutingConfig config) {
        return new AmountRoutingRule(LARGE_ID, LARGE_PRIORITY, ProviderA.NAME, false, config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        int comparison = transaction.getAmount().compareTo(config.getSmallPaymentLimit());
        if (upToLimit) {
            return comparison <= 0;
        }
        return comparison > 0;
    }

    @Override
    public String description() {
        String limit = "R" + config.getSmallPaymentLimit().toPlainString();
        if (upToLimit) {
            return "amount <= " + limit + " routes to " + targetProvider();
        }
        return "amount > " + limit + " routes to " + targetProvider();
    }
}