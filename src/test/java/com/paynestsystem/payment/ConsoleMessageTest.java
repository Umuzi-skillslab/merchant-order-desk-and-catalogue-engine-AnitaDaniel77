package com.paynestsystem.payment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// checks the exact lines each rail and the processor print
class ConsoleMessageTest {

    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();
    private final PrintStream original = System.out;

    @BeforeEach
    void captureConsole() {
        System.setOut(new PrintStream(captured)); // send println here instead of the screen
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(original); // put the real console back
    }

    private String output() {
        return captured.toString();
    }

    @Test
    void cardPaymentPrintsProcessingAndSuccessLines() {
        new PaymentProcessor().processPayment(new CardPayment(), 12700.00);

        assertTrue(output().contains("Processing card payment for R12700.00"));
        assertTrue(output().contains("Payment successful via CARD"));
        assertTrue(output().contains("Amount: R12700.00"));
    }

    @Test
    void eftAndCashOnDeliveryPrintTheirOwnMessages() {
        new PaymentProcessor().processPayment(new EftPayment(), 250.50);
        new PaymentProcessor().processPayment(new CashOnDeliveryPayment(), 99.99);

        assertTrue(output().contains("Processing EFT payment for R250.50"));
        assertTrue(output().contains("Processing cash on delivery payment for R99.99"));
    }

    @Test
    void walletWithTooLittleMoneyPrintsBalanceAndFailure() {
        new PaymentProcessor().processPayment(new WalletPayment(new BigDecimal("100.00")), 500);

        assertTrue(output().contains("Wallet balance too low: R100.00 available."));
        assertTrue(output().contains("Payment failed via WALLET"));
    }

    @Test
    void tapToPayPrintsTapDetectedFirst() {
        new CardPayment().tapToPay(50);

        String text = output();
        assertTrue(text.indexOf("Tap detected") < text.indexOf("Processing card payment for R50.00"));
    }
}