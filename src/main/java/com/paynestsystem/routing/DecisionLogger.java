package com.paynestsystem.routing;

import com.paynestsystem.domain.Transaction;
import com.paynestsystem.risk.RiskAssessment;

// Writes one readable audit line per routing decision.
public class DecisionLogger {

    // Line without risk, used when no risk check was run
    public String format(Transaction transaction, RouteDecision decision) {
        return "[ROUTE] at=" + transaction.getTimestamp()
                + " bank=" + transaction.getBank()
                + " amount=R" + transaction.getAmount().toPlainString()
                + " provider=" + decision.getProviderName()
                + " fallback=" + decision.isFallbackUsed()
                + " rules=" + decision.getAppliedRules()
                + " reason=\"" + decision.getReason() + "\"";
    }

    // Line with the risk level added after the amount
    public String format(Transaction transaction, RouteDecision decision, RiskAssessment risk) {
        return "[ROUTE] at=" + transaction.getTimestamp()
                + " bank=" + transaction.getBank()
                + " amount=R" + transaction.getAmount().toPlainString()
                + " risk=" + risk.getLevel()
                + " provider=" + decision.getProviderName()
                + " fallback=" + decision.isFallbackUsed()
                + " rules=" + decision.getAppliedRules()
                + " reason=\"" + decision.getReason() + "\"";
    }

    public void log(Transaction transaction, RouteDecision decision) {
        System.out.println(format(transaction, decision));
    }

    public void log(Transaction transaction, RouteDecision decision, RiskAssessment risk) {
        System.out.println(format(transaction, decision, risk));
    }
}