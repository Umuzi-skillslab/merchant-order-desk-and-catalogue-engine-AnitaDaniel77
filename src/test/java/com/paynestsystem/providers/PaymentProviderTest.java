package com.paynestsystem.providers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PaymentProviderTest {

    private static final Instant NOW = Instant.parse("2026-12-04T08:00:00Z");
    private final RoutingConfig config = RoutingConfig.defaults();

    private Transaction tx(String bank) {
        return new Transaction(new BigDecimal("250.00"), bank, NOW);
    }

    @Test
    void providersUseTheirConstantNames() {
        assertEquals("PROVIDER_A", new ProviderA(config).name());
        assertEquals("PROVIDER_B", new ProviderB(config).name());
    }

    @Test
    void availableProviderProcessesASupportedBank() {
        ProviderB providerB = new ProviderB(config);
        assertTrue(providerB.isAvailable());
        assertTrue(providerB.process(tx("CAPITEC")));
    }

    @Test
    void switchedOffProviderThrowsUnavailable() {
        ProviderB providerB = new ProviderB(config);
        providerB.setAvailable(false);

        assertFalse(providerB.isAvailable());
        ProviderUnavailableException error = assertThrows(ProviderUnavailableException.class,
                () -> providerB.process(tx("CAPITEC")));
        assertEquals("PROVIDER_B", error.getProviderName());
        assertEquals("PROVIDER_B: provider is unavailable", error.getMessage());
    }

    @Test
    void providerCanBeSwitchedBackOn() {
        ProviderA providerA = new ProviderA(config);
        providerA.setAvailable(false);
        providerA.setAvailable(true);
        assertTrue(providerA.process(tx("ABSA")));
    }

    @Test
    void unsupportedBankIsRejectedWithATypedFailure() {
        ProviderB providerB = new ProviderB(config);
        ProviderRejectedException error = assertThrows(ProviderRejectedException.class,
                () -> providerB.process(tx("ABSA")));
        assertEquals("PROVIDER_B: rejected, ABSA is not supported", error.getMessage());
    }

    @Test
    void bothFailuresShareOneParentType() {
        ProviderA providerA = new ProviderA(config);
        providerA.setAvailable(false);
        assertThrows(ProviderException.class, () -> providerA.process(tx("FNB")));
    }
}