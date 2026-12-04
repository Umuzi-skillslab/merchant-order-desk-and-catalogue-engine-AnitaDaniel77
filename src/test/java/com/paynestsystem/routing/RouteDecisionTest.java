package com.paynestsystem.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.providers.ProviderA;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RouteDecisionTest {

    private final ProviderA providerA = new ProviderA(RoutingConfig.defaults());

    @Test
    void decisionWithProviderKeepsEverything() {
        RouteDecision decision = new RouteDecision(providerA, "amount > R500.00",
                List.of("BANK_SUPPORT=match", "LARGE_AMOUNT=match"), false);

        assertTrue(decision.hasProvider());
        assertEquals("PROVIDER_A", decision.getProviderName());
        assertEquals(List.of("BANK_SUPPORT=match", "LARGE_AMOUNT=match"), decision.getAppliedRules());
        assertFalse(decision.isFallbackUsed());
    }

    @Test
    void decisionWithoutProviderShowsNone() {
        RouteDecision decision = new RouteDecision(null, "no provider supports AFRICAN_BANK",
                List.of("BANK_SUPPORT=no-match"), false);

        assertFalse(decision.hasProvider());
        assertEquals(RouteDecision.NO_PROVIDER, decision.getProviderName());
    }

    @Test
    void appliedRulesCannotBeChangedAfterTheDecision() {
        List<String> rules = new ArrayList<>(List.of("BANK_SUPPORT=match"));
        RouteDecision decision = new RouteDecision(providerA, "ok", rules, false);

        rules.add("SNEAKY=match"); // changing the original list
        assertEquals(1, decision.getAppliedRules().size());
        assertThrows(UnsupportedOperationException.class, () -> decision.getAppliedRules().add("X"));
    }

    @Test
    void invalidDecisionsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RouteDecision(providerA, " ", List.of(), false));
        assertThrows(IllegalArgumentException.class, () -> new RouteDecision(null, "fallback", List.of(), true));
    }
}
