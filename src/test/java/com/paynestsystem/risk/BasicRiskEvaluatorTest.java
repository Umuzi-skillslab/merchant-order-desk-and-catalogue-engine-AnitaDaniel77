package com.paynestsystem.risk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paynestsystem.config.RoutingConfig;
import com.paynestsystem.domain.Transaction;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BasicRiskEvaluatorTest {

    private static final Instant NOW = Instant.parse("2026-12-04T08:00:00Z");

    private InMemoryTransactionHistory history;
    private BasicRiskEvaluator evaluator;

    @BeforeEach
    void setUp() {
        history = new InMemoryTransactionHistory();
        evaluator = new BasicRiskEvaluator(RoutingConfig.defaults(), history);
    }

    private Transaction tx(String amount, String bank, Instant at) {
        return new Transaction(new BigDecimal(amount), bank, at);
    }

    @Test
    void amountTiersSwitchExactlyOnTheThresholds() {
        assertEquals(RiskLevel.LOW, evaluator.evaluate(tx("4999.99", "FNB", NOW)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(tx("5000.00", "FNB", NOW)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(tx("19999.99", "FNB", NOW)));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(tx("20000.00", "FNB", NOW)));
    }

    @Test
    void thirdAttemptInTheWindowIsMediumAndFifthIsHigh() {
        history.record(tx("100.00", "CAPITEC", NOW.minusSeconds(120)));
        assertEquals(RiskLevel.LOW, evaluator.evaluate(tx("100.00", "CAPITEC", NOW))); // 2nd attempt

        history.record(tx("100.00", "CAPITEC", NOW.minusSeconds(60)));
        assertEquals(RiskLevel.MEDIUM, evaluator.evaluate(tx("100.00", "CAPITEC", NOW))); // 3rd attempt

        history.record(tx("100.00", "CAPITEC", NOW.minusSeconds(30)));
        history.record(tx("100.00", "CAPITEC", NOW.minusSeconds(10)));
        assertEquals(RiskLevel.HIGH, evaluator.evaluate(tx("100.00", "CAPITEC", NOW))); // 5th attempt
    }

    @Test
    void windowEdgeCountsButOneSecondOlderDoesNot() {
        history.record(tx("100.00", "FNB", NOW.minusSeconds(600))); // exactly 10 minutes ago
        history.record(tx("100.00", "FNB", NOW.minusSeconds(601))); // just outside
        history.record(tx("100.00", "FNB", NOW.minusSeconds(300)));

        RiskAssessment risk = evaluator.assess(tx("100.00", "FNB", NOW));
        assertEquals(RiskLevel.MEDIUM, risk.getLevel()); // 600s, 300s and this one = 3
    }

    @Test
    void otherBanksDoNotCountTowardsVelocity() {
        history.record(tx("100.00", "FNB", NOW.minusSeconds(60)));
        history.record(tx("100.00", "ABSA", NOW.minusSeconds(30)));
        assertEquals(RiskLevel.LOW, evaluator.evaluate(tx("100.00", "CAPITEC", NOW)));
    }

    @Test
    void finalLevelIsTheHigherOfAmountAndVelocityWithReasons() {
        history.record(tx("100.00", "TYMEBANK", NOW.minusSeconds(60)));
        history.record(tx("100.00", "TYMEBANK", NOW.minusSeconds(30)));

        RiskAssessment risk = evaluator.assess(tx("25000.00", "TYMEBANK", NOW));
        assertEquals(RiskLevel.HIGH, risk.getLevel()); // amount HIGH beats velocity MEDIUM
        assertEquals(2, risk.getReasons().size());
        assertTrue(risk.getReasons().get(0).contains("R25000.00 >= R20000.00"));
        assertTrue(risk.getReasons().get(1).contains("3 attempt(s) for TYMEBANK"));
    }
}