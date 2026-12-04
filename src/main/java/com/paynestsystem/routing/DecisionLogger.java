package com.paynestsystem.routing;

import com.paynestsystem.domain.Transaction;

// Writes one readable audit line per routing decision.
public class DecisionLogger {

    // Builds the line without printing it, so tests can check it
    public String format(Transaction transaction, RouteDecision decision) {
        return "[ROUTE] at=" + transaction.getTimestamp()
                + " bank=" + transaction.getBank()
                + " amount=R" + transaction.getAmount().toPlainString()
                + " provider=" + decision.getProviderName()
                + " fallback=" + decision.isFallbackUsed()
                + " rules=" + decision.getAppliedRules()
                + " reason=\"" + decision.getReason() + "\"";
    }

    public void log(Transaction transaction, RouteDecision decision) {
        System.out.println(format(transaction, decision));
    }
}