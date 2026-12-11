package com.paynestsystem.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import com.paynestsystem.risk.RiskAssessment;
import com.paynestsystem.risk.RiskLevel;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class DecisionLoggerTest {

    private static final Instant NOW = Instant.parse("2026-12-04T08:00:00Z");
    private final DecisionLogger logger = new DecisionLogger();

    @Test
    void fallbackDecisionIsOneReadableLine() {
        Transaction tx = new Transaction(new BigDecimal("120"), "ABSA", NOW);
        RouteDecision decision = new RouteDecision(new ProviderA(RoutingConfig.defaults()),
                "Fallback to PROVIDER_A because PROVIDER_B does not support ABSA",
                List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=skipped", "LARGE_AMOUNT=no-match", "FALLBACK=match"),
                true);

        assertEquals("[ROUTE] at=2026-12-04T08:00:00Z bank=ABSA amount=R120.00 provider=PROVIDER_A fallback=true"
                + " rules=[BANK_SUPPORT=match, SMALL_AMOUNT=skipped, LARGE_AMOUNT=no-match, FALLBACK=match]"
                + " reason=\"Fallback to PROVIDER_A because PROVIDER_B does not support ABSA\"",
                logger.format(tx, decision));
    }

    @Test
    void noProviderDecisionShowsNone() {
        Transaction tx = new Transaction(new BigDecimal("80.00"), "AFRICAN_BANK", NOW);
        RouteDecision decision = new RouteDecision(null, "Bank AFRICAN_BANK is not supported",
                List.of("BANK_SUPPORT=no-match"), false);

        assertEquals("[ROUTE] at=2026-12-04T08:00:00Z bank=AFRICAN_BANK amount=R80.00 provider=NONE fallback=false"
                + " rules=[BANK_SUPPORT=no-match] reason=\"Bank AFRICAN_BANK is not supported\"",
                logger.format(tx, decision));
    }

    @Test
    void riskLevelAndRiskReasonsArePartOfTheAuditLine() {
        Transaction tx = new Transaction(new BigDecimal("120.00"), "CAPITEC", NOW);
        RouteDecision decision = new RouteDecision(new ProviderB(RoutingConfig.defaults()),
                "amount <= R500.00 routes to PROVIDER_B", List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=match"), false);
        RiskAssessment risk = new RiskAssessment(RiskLevel.LOW, List.of("amount R120.00 below R5000.00"));

        assertEquals("[ROUTE] at=2026-12-04T08:00:00Z bank=CAPITEC amount=R120.00 risk=LOW provider=PROVIDER_B"
                + " fallback=false rules=[BANK_SUPPORT=match, SMALL_AMOUNT=match]"
                + " reason=\"amount <= R500.00 routes to PROVIDER_B\""
                + " riskReasons=\"amount R120.00 below R5000.00\"",
                logger.format(tx, decision, risk));
    }

    @Test
    void everyRiskReasonIsKeptInTheAuditLine() {
        Transaction tx = new Transaction(new BigDecimal("6000.00"), "FNB", NOW);
        RouteDecision decision = new RouteDecision(new ProviderA(RoutingConfig.defaults()),
                "amount > R500.00 routes to PROVIDER_A",
                List.of("BANK_SUPPORT=match", "SMALL_AMOUNT=no-match", "LARGE_AMOUNT=match"), false);
        RiskAssessment risk = new RiskAssessment(RiskLevel.MEDIUM,
                List.of("amount R6000.00 >= R5000.00", "3 attempt(s) for FNB in 10 min >= 3"));

        assertEquals("[ROUTE] at=2026-12-04T08:00:00Z bank=FNB amount=R6000.00 risk=MEDIUM provider=PROVIDER_A"
                + " fallback=false rules=[BANK_SUPPORT=match, SMALL_AMOUNT=no-match, LARGE_AMOUNT=match]"
                + " reason=\"amount > R500.00 routes to PROVIDER_A\""
                + " riskReasons=\"amount R6000.00 >= R5000.00; 3 attempt(s) for FNB in 10 min >= 3\"",
                logger.format(tx, decision, risk));
    }
}