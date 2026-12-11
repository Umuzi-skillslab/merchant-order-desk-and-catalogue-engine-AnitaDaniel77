package com.paynestsystem.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RoutingRuleTest {

    private static final Instant NOW = Instant.parse("2026-12-04T08:00:00Z");
    private final RoutingConfig config = RoutingConfig.defaults();

    private Transaction tx(String amount, String bank) {
        return new Transaction(new BigDecimal(amount), bank, NOW);
    }

    @Test
    void smallAmountRuleIncludesTheLimitItself() {
        AmountRoutingRule small = AmountRoutingRule.smallPayments(config);
        assertTrue(small.matches(tx("499.99", "FNB")));
        assertTrue(small.matches(tx("500.00", "FNB")));
        assertFalse(small.matches(tx("500.01", "FNB")));
        assertEquals(ProviderB.NAME, small.targetProvider());
    }

    @Test
    void largeAmountRuleStartsOneCentAboveTheLimit() {
        AmountRoutingRule large = AmountRoutingRule.largePayments(config);
        assertFalse(large.matches(tx("500.00", "FNB")));
        assertTrue(large.matches(tx("500.01", "FNB")));
        assertEquals(ProviderA.NAME, large.targetProvider());
    }

    @Test
    void bankSupportRuleIsAGateWithNoTarget() {
        BankSupportRule gate = new BankSupportRule(config);
        assertTrue(gate.matches(tx("100.00", "ABSA")));
        assertFalse(gate.matches(tx("100.00", "AFRICAN_BANK")));
        assertEquals(RuleType.GATE, gate.type());
        assertNull(gate.targetProvider());
    }

    @Test
    void fallbackRuleNeedsTheFallbackProviderToSupportTheBank() {
        FallbackRule fallback = new FallbackRule(config);
        assertTrue(fallback.matches(tx("100.00", "NEDBANK")));
        assertFalse(fallback.matches(tx("100.00", "AFRICAN_BANK")));
        assertEquals(ProviderA.NAME, fallback.targetProvider());
        assertEquals(RuleType.FALLBACK, fallback.type());
    }

    @Test
    void prioritiesFollowTheDocumentedOrder() {
                int small = AmountRoutingRule.smallPayments(config).priority();
        int large = AmountRoutingRule.largePayments(config).priority();
        assertTrue(BankSupportRule.PRIORITY < small);
        assertTrue(small < large);
        assertTrue(large < FallbackRule.PRIORITY);
    }

    @Test
    void descriptionsReadTheLimitFromConfig() {
        assertEquals("amount <= R500.00 routes to PROVIDER_B",
                AmountRoutingRule.smallPayments(config).description());
        assertEquals("amount > R500.00 routes to PROVIDER_A",
                AmountRoutingRule.largePayments(config).description());
    }
}