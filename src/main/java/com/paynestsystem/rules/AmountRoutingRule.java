package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;

// Primary rule on amount: small and large payments go to the providers named in the config.
public class AmountRoutingRule extends AbstractRoutingRule {

    public static final String SMALL_ID = "SMALL_AMOUNT";
    public static final String LARGE_ID = "LARGE_AMOUNT";

    private final boolean upToLimit; // true: amount <= limit, false: amount > limit

    private AmountRoutingRule(String id, int priority, String targetProvider, boolean upToLimit,
            RoutingConfig config) {
        super(id, priority, RuleType.PRIMARY, targetProvider, config);
        this.upToLimit = upToLimit;
    }

    // Amount up to and including the small payment limit goes to the small payment provider
    public static AmountRoutingRule smallPayments(RoutingConfig config) {
        return new AmountRoutingRule(SMALL_ID, config.getSmallPaymentPriority(),
                config.getSmallPaymentProvider(), true, config);
    }

    // Amount above the small payment limit goes to the large payment provider
    public static AmountRoutingRule largePayments(RoutingConfig config) {
        return new AmountRoutingRule(LARGE_ID, config.getLargePaymentPriority(),
                config.getLargePaymentProvider(), false, config);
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