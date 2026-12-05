package com.paynestsystem.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class WalletPaymentTest {

    @Test
    void walletRefusesPaymentAboveItsBalance() {
        WalletPayment wallet = new WalletPayment(new BigDecimal("100.00"));
        assertFalse(wallet.processPayment(500)); // too much, so it fails
        assertEquals(new BigDecimal("100.00"), wallet.getBalance()); // balance untouched
    }

    @Test
    void walletBalanceGoesDownAfterPayment() {
        WalletPayment wallet = new WalletPayment(new BigDecimal("1000.00"));
        assertTrue(wallet.processPayment(400));
        assertEquals(new BigDecimal("600.00"), wallet.getBalance());
    }

    @Test
    void walletBalanceStaysExactAfterCents() {
        WalletPayment wallet = new WalletPayment(new BigDecimal("1.00"));
        assertTrue(wallet.processPayment(0.10));
        assertTrue(wallet.processPayment(0.20));
        assertEquals(new BigDecimal("0.70"), wallet.getBalance()); // double maths would drift here
    }
}