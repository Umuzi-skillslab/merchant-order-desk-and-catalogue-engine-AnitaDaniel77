package com.paynestsystem.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Parent class for every rail: holds the label and the checks they all share.
public abstract class AbstractPaymentMethod implements PaymentMethod {

    private final String paymentType;

    protected AbstractPaymentMethod(String paymentType) {
        this.paymentType = paymentType; // every rail must give us its name
    }

    @Override
    public String getPaymentType() {
        return paymentType;
    }

    // Shared rule: the amount must be above zero
    protected void checkAmount(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
    }

    // The double from the brief's contract becomes exact money once, at the boundary
    protected static BigDecimal toMoney(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    // Shared look for amounts in messages, e.g. R12700.00, the same on every computer
    protected static String rand(double amount) {
        return rand(toMoney(amount));
    }

    protected static String rand(BigDecimal amount) {
        return "R" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString(); // no locale, always a dot
    }
}