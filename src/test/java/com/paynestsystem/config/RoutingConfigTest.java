package com.paynestsystem.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoutingConfigTest {

    private final RoutingConfig config = RoutingConfig.defaults();

    @Test
    void defaultsHoldTheDocumentedValues() {
        assertEquals(new BigDecimal("500.00"), config.getSmallPaymentLimit());
        assertEquals(ProviderB.NAME, config.getSmallPaymentProvider());
        assertEquals(10, config.getSmallPaymentPriority());
        assertEquals(ProviderA.NAME, config.getLargePaymentProvider());
        assertEquals(20, config.getLargePaymentPriority());
        assertEquals(ProviderA.NAME, config.getFallbackProvider());
        assertEquals(new BigDecimal("5000.00"), config.getMediumRiskAmount());
        assertEquals(new BigDecimal("20000.00"), config.getHighRiskAmount());
        assertEquals(Duration.ofMinutes(10), config.getVelocityWindow());
        assertEquals(3, config.getMediumRiskCount());
        assertEquals(5, config.getHighRiskCount());
    }

    @Test
    void bankSupportIsCheckedPerProvider() {
        assertTrue(config.supportsBank(ProviderA.NAME, "ABSA"));
        assertFalse(config.supportsBank(ProviderB.NAME, "ABSA"));
        assertTrue(config.supportsBank(ProviderB.NAME, "CAPITEC"));
        assertFalse(config.supportsBank("PROVIDER_X", "CAPITEC"));
    }

    @Test
    void unknownBankIsNotSupportedByAnyProvider() {
        assertTrue(config.isBankSupportedByAnyProvider("NEDBANK"));
        assertFalse(config.isBankSupportedByAnyProvider("AFRICAN_BANK"));
    }

    @Test
    void bankListsCannotBeChangedFromOutside() {
        Set<String> banks = config.getSupportedBanks(ProviderB.NAME);
        assertThrows(UnsupportedOperationException.class, () -> banks.add("ABSA"));
    }

    @Test
    void invalidConfigIsRejected() {
        Map<String, Set<String>> banks = Map.of(ProviderA.NAME, Set.of("FNB"));
        BigDecimal limit = new BigDecimal("500");
        BigDecimal medium = new BigDecimal("5000");
        BigDecimal high = new BigDecimal("20000");
        Duration window = Duration.ofMinutes(10);
        String a = ProviderA.NAME;

        // medium risk amount not below high
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingConfig(limit, a, 10, a, 20, banks, a, high, medium, window, 3, 5));
        // fallback provider that is not configured
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingConfig(limit, a, 10, a, 20, banks, ProviderB.NAME, medium, high, window, 3, 5));
        // medium count not below high count
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingConfig(limit, a, 10, a, 20, banks, a, medium, high, window, 5, 5));
        // zero small payment limit
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingConfig(BigDecimal.ZERO, a, 10, a, 20, banks, a, medium, high, window, 3, 5));
        // small payment provider that is not configured
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingConfig(limit, ProviderB.NAME, 10, a, 20, banks, a, medium, high, window, 3, 5));
        // primary priority in the fallback slot
        assertThrows(IllegalArgumentException.class,
                () -> new RoutingConfig(limit, a, 10, a, 100, banks, a, medium, high, window, 3, 5));
    }
}