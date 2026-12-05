package com.paynestsystem.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class WalletPayment extends AbstractPaymentMethod implements TapToPay {

    private static final BigDecimal DEFAULT_BALANCE = new BigDecimal("100000.00"); // starting balance for the demo
    private BigDecimal balance; // money left in the wallet, exact to the cent

    public WalletPayment() {
        this(DEFAULT_BALANCE);
    }

    public WalletPayment(BigDecimal balance) {
        super("WALLET");
        if (balance == null || balance.signum() < 0) {
            throw new IllegalArgumentException("Balance cannot be negative.");
        }
        this.balance = balance.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getBalance() {
        return balance;
    }

    @Override
    public boolean processPayment(double amount) {
        checkAmount(amount); // shared rule from the parent
        BigDecimal toPay = toMoney(amount); // compare and subtract in BigDecimal, not double
        if (toPay.compareTo(balance) > 0) { // wallet's own rule
            System.out.println("Wallet balance too low: " + rand(balance) + " available.");
            return false;
        }
        balance = balance.subtract(toPay); // take the money off the wallet
        System.out.println("Processing wallet payment for " + rand(toPay));
        return true;
    }

    @Override
    public boolean tapToPay(double amount) {
        System.out.println("Tap detected");
        return processPayment(amount);
    }
}