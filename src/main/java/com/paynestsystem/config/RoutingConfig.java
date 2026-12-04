package com.paynestsystem.config;

import com.paynestsystem.providers.ProviderA;
import com.paynestsystem.providers.ProviderB;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Every routing and risk threshold lives here, so the rules never hold magic numbers.
public final class RoutingConfig {

    private final BigDecimal smallPaymentLimit; // amounts up to this go to the small-payment provider
    private final Map<String, Set<String>> supportedBanks; // provider name -> banks it can process
    private final String fallbackProvider; // used only when the bank is supported but no primary qualifies
    private final BigDecimal mediumRiskAmount; // from this amount risk is at least MEDIUM
    private final BigDecimal highRiskAmount; // from this amount risk is HIGH
    private final Duration velocityWindow; // how far back we count recent attempts
    private final int mediumRiskCount; // this many recent attempts makes risk MEDIUM
    private final int highRiskCount; // this many recent attempts makes risk HIGH

    public RoutingConfig(BigDecimal smallPaymentLimit, Map<String, Set<String>> supportedBanks,
            String fallbackProvider, BigDecimal mediumRiskAmount, BigDecimal highRiskAmount,
            Duration velocityWindow, int mediumRiskCount, int highRiskCount) {
        requirePositive(smallPaymentLimit, "Small payment limit");
        requirePositive(mediumRiskAmount, "Medium risk amount");
        requirePositive(highRiskAmount, "High risk amount");
        if (mediumRiskAmount.compareTo(highRiskAmount) >= 0) {
            throw new IllegalArgumentException("Medium risk amount must be below high risk amount.");
        }
        if (velocityWindow == null || velocityWindow.isZero() || velocityWindow.isNegative()) {
            throw new IllegalArgumentException("Velocity window must be longer than zero.");
        }
        if (mediumRiskCount < 1 || mediumRiskCount >= highRiskCount) {
            throw new IllegalArgumentException("Risk counts must be at least 1 and medium must be below high.");
        }
        if (supportedBanks == null || supportedBanks.isEmpty()) {
            throw new IllegalArgumentException("At least one provider with supported banks is required.");
        }
        if (fallbackProvider == null || !supportedBanks.containsKey(fallbackProvider)) {
            throw new IllegalArgumentException("Fallback provider must be one of the configured providers.");
        }

        this.smallPaymentLimit = smallPaymentLimit.setScale(2, RoundingMode.HALF_UP);
        this.supportedBanks = copyBanks(supportedBanks);
        this.fallbackProvider = fallbackProvider;
        this.mediumRiskAmount = mediumRiskAmount.setScale(2, RoundingMode.HALF_UP);
        this.highRiskAmount = highRiskAmount.setScale(2, RoundingMode.HALF_UP);
        this.velocityWindow = velocityWindow;
        this.mediumRiskCount = mediumRiskCount;
        this.highRiskCount = highRiskCount;
    }

    // The PayNest defaults, documented in the README
    public static RoutingConfig defaults() {
        Map<String, Set<String>> banks = new HashMap<>();
        banks.put(ProviderA.NAME, Set.of("ABSA", "CAPITEC", "FNB", "NEDBANK", "STANDARD_BANK", "TYMEBANK"));
        banks.put(ProviderB.NAME, Set.of("CAPITEC", "FNB", "TYMEBANK"));

        return new RoutingConfig(
                new BigDecimal("500.00"),
                banks,
                ProviderA.NAME,
                new BigDecimal("5000.00"),
                new BigDecimal("20000.00"),
                Duration.ofMinutes(10),
                3,
                5);
    }

    // True when this provider is configured to process this bank
    public boolean supportsBank(String providerName, String bank) {
        Set<String> banks = supportedBanks.get(providerName);
        return banks != null && banks.contains(bank);
    }

    // True when at least one provider can process this bank
    public boolean isBankSupportedByAnyProvider(String bank) {
        for (Set<String> banks : supportedBanks.values()) {
            if (banks.contains(bank)) {
                return true;
            }
        }
        return false;
    }

    public BigDecimal getSmallPaymentLimit() {
        return smallPaymentLimit;
    }

    public Set<String> getSupportedBanks(String providerName) {
        Set<String> banks = supportedBanks.get(providerName);
        return banks != null ? banks : Collections.emptySet();
    }

    public Set<String> getProviderNames() {
        return supportedBanks.keySet();
    }

    public String getFallbackProvider() {
        return fallbackProvider;
    }

    public BigDecimal getMediumRiskAmount() {
        return mediumRiskAmount;
    }

    public BigDecimal getHighRiskAmount() {
        return highRiskAmount;
    }

    public Duration getVelocityWindow() {
        return velocityWindow;
    }

    public int getMediumRiskCount() {
        return mediumRiskCount;
    }

    public int getHighRiskCount() {
        return highRiskCount;
    }

    private static void requirePositive(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(label + " must be greater than zero.");
        }
    }

    // Sorted, read-only copies so nobody can change the config after it is built
    private static Map<String, Set<String>> copyBanks(Map<String, Set<String>> source) {
        Map<String, Set<String>> copy = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : source.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableSet(new TreeSet<>(entry.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }
}