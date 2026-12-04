package com.paynestsystem.app;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.PaymentProvider;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import com.paynestsystem.providers.ProviderException;
import com.paynestsystem.risk.BasicRiskEvaluator;
import com.paynestsystem.risk.InMemoryTransactionHistory;
import com.paynestsystem.risk.RiskAssessment;
import com.paynestsystem.routing.DecisionLogger;
import com.paynestsystem.routing.DefaultRoutingEngine;
import com.paynestsystem.routing.RouteDecision;
import com.paynestsystem.rules.AmountRoutingRule;
import com.paynestsystem.rules.BankSupportRule;
import com.paynestsystem.rules.FallbackRule;
import com.paynestsystem.rules.RoutingRule;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// Runs the Capstone 4 scenarios end to end: route, assess risk, log, pay.
public class RoutingDemo {

    private static final Instant START = Instant.parse("2026-12-04T08:00:00Z"); // fixed, so output never changes

    private final ProviderA providerA;
    private final ProviderB providerB;
    private final DefaultRoutingEngine engine;
    private final BasicRiskEvaluator riskEvaluator;
    private final InMemoryTransactionHistory history = new InMemoryTransactionHistory();
    private final DecisionLogger logger = new DecisionLogger();

    public RoutingDemo() {
        RoutingConfig config = RoutingConfig.defaults();
        providerA = new ProviderA(config);
        providerB = new ProviderB(config);

        List<RoutingRule> rules = List.of(
                new BankSupportRule(config),
                AmountRoutingRule.smallPayments(config),
                AmountRoutingRule.largePayments(config),
                new FallbackRule(config));
        List<PaymentProvider> providers = List.of(providerA, providerB);

        engine = new DefaultRoutingEngine(rules, providers);
        riskEvaluator = new BasicRiskEvaluator(config, history);
    }

    public static void main(String[] args) {
        new RoutingDemo().runAll();
    }

    public void runAll() {
        scenario("1. Low amount, supported bank", tx("120.00", "CAPITEC", 0));
        scenario("2. Large amount", tx("7500.00", "FNB", 1));
        scenario("3. Unsupported bank", tx("80.00", "AFRICAN_BANK", 2));
        scenario("4. Fallback: Provider B does not support the bank", tx("250.00", "ABSA", 3));

        providerB.setAvailable(false); // simulate an outage
        scenario("5. Fallback: Provider B is down", tx("300.00", "CAPITEC", 4));
        scenario("6. Velocity: third CAPITEC attempt in 10 minutes", tx("90.00", "CAPITEC", 6));

        providerA.setAvailable(false); // now both are down
        scenario("7. Every provider down", tx("150.00", "FNB", 8));
    }

    private void scenario(String title, Transaction transaction) {
        System.out.println();
        System.out.println("== " + title + ": " + transaction);

        RiskAssessment risk = riskEvaluator.assess(transaction);
        RouteDecision decision = engine.route(transaction);
        logger.log(transaction, decision, risk);
        System.out.println("   risk reasons: " + risk.getReasons());

        if (decision.hasProvider()) {
            try {
                decision.getSelectedProvider().process(transaction);
                System.out.println("   paid via " + decision.getProviderName());
            } catch (ProviderException e) {
                System.out.println("   payment failed: " + e.getMessage());
            }
        } else {
            System.out.println("   not paid: no provider chosen");
        }
        history.record(transaction); // saved after the check, so it counts for later attempts
    }

    private static Transaction tx(String amount, String bank, int minutesAfterStart) {
        return new Transaction(new BigDecimal(amount), bank, START.plusSeconds(minutesAfterStart * 60L));
    }
}