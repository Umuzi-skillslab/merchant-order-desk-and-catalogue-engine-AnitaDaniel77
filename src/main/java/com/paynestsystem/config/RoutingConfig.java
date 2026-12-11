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

// Every routing and risk setting lives here, so the rules never hold magic numbers or provider names.
public final class RoutingConfig {

    public static final int LOWEST_PRIMARY_PRIORITY = 1; // 0 belongs to the bank support gate
    public static final int HIGHEST_PRIMARY_PRIORITY = 99; // 100 belongs to the fallback

    private final BigDecimal smallPaymentLimit; // amounts up to this go to the small-payment provider
    private final String smallPaymentProvider; // provider for amounts up to the limit
    private final int smallPaymentPriority; // when the small-amount rule runs, lower runs first
    private final String largePaymentProvider; // provider for amounts above the limit
    private final int largePaymentPriority; // when the large-amount rule runs
    private final Map<String, Set<String>> supportedBanks; // provider name -> banks it can process
    private final String fallbackProvider; // used only when the bank is supported but no primary qualifies
    private final BigDecimal mediumRiskAmount; // from this amount risk is at least MEDIUM
    private final BigDecimal highRiskAmount; // from this amount risk is HIGH
    private final Duration velocityWindow; // how far back we count recent attempts
    private final int mediumRiskCount; // this many recent attempts makes risk MEDIUM
    private final int highRiskCount; // this many recent attempts makes risk HIGH

    public RoutingConfig(BigDecimal smallPaymentLimit,
            String smallPaymentProvider, int smallPaymentPriority,
            String largePaymentProvider, int largePaymentPriority,
            Map<String, Set<String>> supportedBanks, String fallbackProvider,
            BigDecimal mediumRiskAmount, BigDecimal highRiskAmount,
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
        requireConfiguredProvider(smallPaymentProvider, supportedBanks, "Small payment provider");
        requireConfiguredProvider(largePaymentProvider, supportedBanks, "Large payment provider");
        requirePrimaryPriority(smallPaymentPriority, "Small payment priority");
        requirePrimaryPriority(largePaymentPriority, "Large payment priority");

        this.smallPaymentLimit = smallPaymentLimit.setScale(2, RoundingMode.HALF_UP);
        this.smallPaymentProvider = smallPaymentProvider;
        this.smallPaymentPriority = smallPaymentPriority;
        this.largePaymentProvider = largePaymentProvider;
        this.largePaymentPriority = largePaymentPriority;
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
                ProviderB.NAME, 10, // small payments: Provider B, runs first
                ProviderA.NAME, 20, // large payments: Provider A, runs second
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

    public String getSmallPaymentProvider() {
        return smallPaymentProvider;
    }

    public int getSmallPaymentPriority() {
        return smallPaymentPriority;
    }

    public String getLargePaymentProvider() {
        return largePaymentProvider;
    }

    public int getLargePaymentPriority() {
        return largePaymentPriority;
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

    private static void requireConfiguredProvider(String provider, Map<String, Set<String>> banks, String label) {
        if (provider == null || !banks.containsKey(provider)) {
            throw new IllegalArgumentException(label + " must be one of the configured providers.");
        }
    }

    // Primary rules must run after the gate and before the fallback
    private static void requirePrimaryPriority(int priority, String label) {
        if (priority < LOWEST_PRIMARY_PRIORITY || priority > HIGHEST_PRIMARY_PRIORITY) {
            throw new IllegalArgumentException(label + " must be between " + LOWEST_PRIMARY_PRIORITY
                    + " and " + HIGHEST_PRIMARY_PRIORITY + ".");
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