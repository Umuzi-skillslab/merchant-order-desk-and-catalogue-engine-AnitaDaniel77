package com.paynestsystem.app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RoutingDemoTest {

    private final PrintStream originalOut = System.out;
    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();

    @BeforeEach
    void captureConsole() {
        System.setOut(new PrintStream(captured));
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(originalOut);
    }

    @Test
    void demoShowsLowAmountUnsupportedBankAndFallback() {
        new RoutingDemo().runAll();
        String output = captured.toString();

        assertTrue(output.contains("bank=CAPITEC amount=R120.00 risk=LOW provider=PROVIDER_B fallback=false"));
        assertTrue(output.contains("bank=AFRICAN_BANK amount=R80.00 risk=LOW provider=NONE fallback=false"));
        assertTrue(output.contains("bank=ABSA amount=R250.00 risk=LOW provider=PROVIDER_A fallback=true"));
        assertTrue(output.contains("Fallback to PROVIDER_A because PROVIDER_B is unavailable"));
        assertTrue(output.contains("bank=CAPITEC amount=R90.00 risk=MEDIUM"));
    }
}