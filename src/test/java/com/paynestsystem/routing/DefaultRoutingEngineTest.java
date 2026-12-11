package com.paynestsystem.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.BasePaymentProvider;
import com.paynestsystem.providers.PaymentProvider;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import com.paynestsystem.rules.AbstractRoutingRule;
import com.paynestsystem.rules.AmountRoutingRule;
import com.paynestsystem.rules.BankSupportRule;
import com.paynestsystem.rules.FallbackRule;
import com.paynestsystem.rules.RoutingRule;
import com.paynestsystem.rules.RuleType;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DefaultRoutingEngineTest {

    private static final Instant NOW = Instant.parse("2026-12-04T08:00:00Z");

    private RoutingConfig config;
    private ProviderA providerA;
    private ProviderB providerB;
    private DefaultRoutingEngine engine;

    @BeforeEach
    void setUp() {
        config = RoutingConfig.defaults();
        providerA = new ProviderA(config);
        providerB = new ProviderB(config);
        engine = new DefaultRoutingEngine(standardRules(config), List.of(providerA, providerB));
    }

    private static List<RoutingRule> standardRules(RoutingConfig config) {
        return List.of(new BankSupportRule(config), AmountRoutingRule.smallPayments(config),
                AmountRoutingRule.largePayments(config), new FallbackRule(config));
    }

    private Transaction tx(String amount, String bank) {
        return new Transaction(new BigDecimal(amount), bank, NOW);
    }

    @Test
    void lowAmountOnSupportedBankGoesToProviderB() {
        RouteDecision decision = engine.route(tx("120.00", "CAPITEC"));

        assertEquals(ProviderB.NAME, decision.getProviderName());
        assertFalse(decision.isFallbackUsed());
        assertEquals(List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=match"), decision.getAppliedRules());
        assertEquals("amount <= R500.00 routes to PROVIDER_B", decision.getReason());
    }

    @Test
    void limitItselfIsSmallAndOneCentMoreIsLarge() {
        assertEquals(ProviderB.NAME, engine.route(tx("500.00", "FNB")).getProviderName());

        RouteDecision large = engine.route(tx("500.01", "FNB"));
        assertEquals(ProviderA.NAME, large.getProviderName());
        assertEquals(List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=no-match", "LARGE_AMOUNT=match"),
                large.getAppliedRules());
    }

    @Test
    void unsupportedBankGetsNoProviderAndNoFallback() {
        RouteDecision decision = engine.route(tx("120.00", "AFRICAN_BANK"));

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertTrue(decision.getReason().contains("AFRICAN_BANK"));
        assertEquals(List.of("BANK_SUPPORT=no-match"), decision.getAppliedRules());
    }

    @Test
    void supportedBankThatPrimaryCannotTakeFallsBackWithReason() {
        RouteDecision decision = engine.route(tx("120.00", "ABSA"));

        assertEquals(ProviderA.NAME, decision.getProviderName());
        assertTrue(decision.isFallbackUsed());
        assertEquals("Fallback to PROVIDER_A because PROVIDER_B does not support ABSA", decision.getReason());
        assertEquals(List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=skipped", "LARGE_AMOUNT=no-match",
                "FALLBACK=match"), decision.getAppliedRules());
    }

    @Test
    void providerBDownFallsBackToProviderA() {
        providerB.setAvailable(false);
        RouteDecision decision = engine.route(tx("120.00", "CAPITEC"));

        assertEquals(ProviderA.NAME, decision.getProviderName());
        assertTrue(decision.isFallbackUsed());
        assertEquals("Fallback to PROVIDER_A because PROVIDER_B is unavailable", decision.getReason());
    }

    @Test
    void everyProviderDownMeansNoProviderAndNoFallbackFlag() {
        providerA.setAvailable(false);
        providerB.setAvailable(false);
        RouteDecision decision = engine.route(tx("120.00", "CAPITEC"));

        assertNull(decision.getSelectedProvider());
        assertFalse(decision.isFallbackUsed());
        assertEquals("No provider available: PROVIDER_B is unavailable; PROVIDER_A is unavailable",
                decision.getReason());
    }

    @Test
    void rulesRunByPriorityNotByListOrder() {
        List<RoutingRule> shuffled = List.of(new FallbackRule(config), AmountRoutingRule.largePayments(config),
                new BankSupportRule(config), AmountRoutingRule.smallPayments(config));
        DefaultRoutingEngine shuffledEngine = new DefaultRoutingEngine(shuffled, List.of(providerB, providerA));

        RouteDecision decision = shuffledEngine.route(tx("900.00", "NEDBANK"));
        assertEquals(List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=no-match", "LARGE_AMOUNT=match"),
                decision.getAppliedRules());
        assertEquals(ProviderA.NAME, decision.getProviderName());
    }

    @Test
    void equalPriorityIsBrokenByRuleIdAlphabetically() {
        RoutingRule beta = new AlwaysRule("BETA", 10, ProviderA.NAME, config);
        RoutingRule alpha = new AlwaysRule("ALPHA", 10, ProviderB.NAME, config);
        DefaultRoutingEngine tieEngine = new DefaultRoutingEngine(List.of(beta, alpha), List.of(providerA, providerB));

        RouteDecision decision = tieEngine.route(tx("120.00", "CAPITEC"));
        assertEquals(ProviderB.NAME, decision.getProviderName()); // ALPHA comes before BETA
        assertEquals(List.of("ALPHA=match"), decision.getAppliedRules());
    }

    @Test
    void laterPrimaryWinReasonAlsoNamesEarlierSkippedProvider() {
        RoutingRule alpha = new AlwaysRule("ALPHA", 10, ProviderB.NAME, config);
        RoutingRule beta = new AlwaysRule("BETA", 20, ProviderA.NAME, config);
        DefaultRoutingEngine customEngine = new DefaultRoutingEngine(List.of(alpha, beta), List.of(providerA, providerB));
        providerB.setAvailable(false);

        RouteDecision decision = customEngine.route(tx("120.00", "CAPITEC"));
        assertEquals(ProviderA.NAME, decision.getProviderName());
        assertFalse(decision.isFallbackUsed());
        assertEquals(List.of("ALPHA=skipped", "BETA=match"), decision.getAppliedRules());
        assertEquals("BETA routes to PROVIDER_A (skipped earlier: PROVIDER_B is unavailable)", decision.getReason());
    }

    @Test
    void providerCPlugsInWithAConfigEntryAndOneRule() {
        RoutingConfig withC = new RoutingConfig(new BigDecimal("500.00"),
                ProviderB.NAME, 10, ProviderA.NAME, 20,
                Map.of(ProviderA.NAME, Set.of("ABSA", "CAPITEC", "FNB"),
                        ProviderB.NAME, Set.of("CAPITEC", "FNB"),
                        ProviderC.NAME, Set.of("AFRICAN_BANK")),
                ProviderA.NAME, new BigDecimal("5000.00"), new BigDecimal("20000.00"),
                Duration.ofMinutes(10), 3, 5);
        List<RoutingRule> rules = List.of(new BankSupportRule(withC), AmountRoutingRule.smallPayments(withC),
                new AlwaysRule("PROVIDER_C_BANKS", 15, ProviderC.NAME, withC),
                AmountRoutingRule.largePayments(withC), new FallbackRule(withC));
        List<PaymentProvider> providers = List.of(new ProviderA(withC), new ProviderB(withC), new ProviderC(withC));

        RouteDecision decision = new DefaultRoutingEngine(rules, providers).route(tx("120.00", "AFRICAN_BANK"));
        assertEquals(ProviderC.NAME, decision.getProviderName());
        assertFalse(decision.isFallbackUsed());
    }

        @Test
    void customConfigMovesTheLimitAndSwapsTheProviders() {
        RoutingConfig custom = new RoutingConfig(new BigDecimal("1000.00"),
                ProviderA.NAME, 10, ProviderB.NAME, 20,
                Map.of(ProviderA.NAME, Set.of("ABSA", "FNB"),
                        ProviderB.NAME, Set.of("FNB")),
                ProviderA.NAME, new BigDecimal("5000.00"), new BigDecimal("20000.00"),
                Duration.ofMinutes(10), 3, 5);
        DefaultRoutingEngine customEngine = new DefaultRoutingEngine(standardRules(custom),
                List.of(new ProviderA(custom), new ProviderB(custom)));

        RouteDecision atLimit = customEngine.route(tx("1000.00", "FNB"));
        assertEquals(ProviderA.NAME, atLimit.getProviderName());
        assertEquals("amount <= R1000.00 routes to PROVIDER_A", atLimit.getReason());

        RouteDecision oneCentOver = customEngine.route(tx("1000.01", "FNB"));
        assertEquals(ProviderB.NAME, oneCentOver.getProviderName());
        assertEquals(List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=no-match", "LARGE_AMOUNT=match"),
                oneCentOver.getAppliedRules());
        assertEquals("amount > R1000.00 routes to PROVIDER_B", oneCentOver.getReason());

        // with the defaults R400 goes to Provider B, here the config sends it to Provider A
        assertEquals(ProviderB.NAME, engine.route(tx("400.00", "FNB")).getProviderName());
        assertEquals(ProviderA.NAME, customEngine.route(tx("400.00", "FNB")).getProviderName());
    }

    @Test
    void invalidEngineSetupIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new DefaultRoutingEngine(List.of(), List.of(providerA)));
        assertThrows(IllegalArgumentException.class,
                () -> new DefaultRoutingEngine(standardRules(config), List.of(providerA, new ProviderA(config))));
    }

    // Test-only rule that always matches, used for tie-break and Provider C
    private static class AlwaysRule extends AbstractRoutingRule {
        AlwaysRule(String id, int priority, String target, RoutingConfig config) {
            super(id, priority, RuleType.PRIMARY, target, config);
        }

        @Override
        public boolean matches(Transaction transaction) {
            return true;
        }

        @Override
        public String description() {
            return id() + " routes to " + targetProvider();
        }
    }

    // Test-only third provider, showing where Provider C plugs in
    private static class ProviderC extends BasePaymentProvider {
        static final String NAME = "PROVIDER_C";

        ProviderC(RoutingConfig config) {
            super(NAME, config.getSupportedBanks(NAME));
        }
    }
}