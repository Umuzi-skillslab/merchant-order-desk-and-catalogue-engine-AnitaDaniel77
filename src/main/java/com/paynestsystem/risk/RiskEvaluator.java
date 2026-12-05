package com.paynestsystem.risk;

import com.paynestsystem.domain.Transaction;

// Scores how risky a transaction is.
public interface RiskEvaluator {

    // Full result: level plus reasons
    RiskAssessment assess(Transaction transaction);

    // Shortcut when only the level is needed
    default RiskLevel evaluate(Transaction transaction) {
        return assess(transaction).getLevel();
    }
}