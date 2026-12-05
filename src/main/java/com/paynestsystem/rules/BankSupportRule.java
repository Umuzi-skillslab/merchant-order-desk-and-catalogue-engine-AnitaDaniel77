package com.paynestsystem.rules;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;

// Gate rule: the bank must be supported by at least one configured provider.
public class BankSupportRule extends AbstractRoutingRule {

    public static final String ID = "BANK_SUPPORT";
    public static final int PRIORITY = 0; // always checked first

    public BankSupportRule(RoutingConfig config) {
        super(ID, PRIORITY, RuleType.GATE, null, config);
    }

    @Override
    public boolean matches(Transaction transaction) {
        return config.isBankSupportedByAnyProvider(transaction.getBank());
    }

    @Override
    public String description() {
        return "bank must be supported by at least one provider";
    }
}