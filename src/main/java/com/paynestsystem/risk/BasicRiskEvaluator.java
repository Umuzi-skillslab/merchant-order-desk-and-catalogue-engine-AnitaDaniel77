package com.paynestsystem.risk;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// Risk = the higher of an amount tier and a velocity tier, all thresholds from RoutingConfig.
public class BasicRiskEvaluator implements RiskEvaluator {

    private final RoutingConfig config;
    private final TransactionHistory history;

    public BasicRiskEvaluator(RoutingConfig config, TransactionHistory history) {
        if (config == null || history == null) {
            throw new IllegalArgumentException("Config and history are required.");
        }
        this.config = config;
        this.history = history;
    }

    @Override
    public RiskAssessment assess(Transaction transaction) {
        List<String> reasons = new ArrayList<>();
        RiskLevel amountLevel = amountTier(transaction, reasons);
        RiskLevel velocityLevel = velocityTier(transaction, reasons);
        return new RiskAssessment(amountLevel.higherOf(velocityLevel), reasons);
    }

    // R20000.00 and up is HIGH, R5000.00 and up is MEDIUM, anything lower is LOW
    private RiskLevel amountTier(Transaction transaction, List<String> reasons) {
        String amount = "R" + transaction.getAmount().toPlainString();
        if (transaction.getAmount().compareTo(config.getHighRiskAmount()) >= 0) {
            reasons.add("amount " + amount + " >= R" + config.getHighRiskAmount().toPlainString());
            return RiskLevel.HIGH;
        }
        if (transaction.getAmount().compareTo(config.getMediumRiskAmount()) >= 0) {
            reasons.add("amount " + amount + " >= R" + config.getMediumRiskAmount().toPlainString());
            return RiskLevel.MEDIUM;
        }
        reasons.add("amount " + amount + " below R" + config.getMediumRiskAmount().toPlainString());
        return RiskLevel.LOW;
    }

    // Counts this attempt plus earlier ones for the same bank inside the window
    private RiskLevel velocityTier(Transaction transaction, List<String> reasons) {
        Instant to = transaction.getTimestamp();
        Instant from = to.minus(config.getVelocityWindow());
        int attempts = history.countForBank(transaction.getBank(), from, to) + 1; // + 1 for this attempt
        String text = attempts + " attempt(s) for " + transaction.getBank() + " in "
                + config.getVelocityWindow().toMinutes() + " min";

        if (attempts >= config.getHighRiskCount()) {
            reasons.add(text + " >= " + config.getHighRiskCount());
            return RiskLevel.HIGH;
        }
        if (attempts >= config.getMediumRiskCount()) {
            reasons.add(text + " >= " + config.getMediumRiskCount());
            return RiskLevel.MEDIUM;
        }
        reasons.add(text);
        return RiskLevel.LOW;
    }
}