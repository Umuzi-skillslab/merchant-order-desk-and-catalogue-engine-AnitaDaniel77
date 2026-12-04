package com.paynestsystem.risk;

// Risk of a transaction, listed from lowest to highest.
public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH;

    // Returns whichever of the two levels is more serious
    public RiskLevel higherOf(RiskLevel other) {
        if (other.ordinal() > this.ordinal()) {
            return other;
        }
        return this;
    }
}