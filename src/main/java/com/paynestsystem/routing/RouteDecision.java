package com.paynestsystem.routing;

import com.paynestsystem.providers.PaymentProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// The engine's answer: which provider was chosen, why, which rules ran in order, and if fallback was used.
public final class RouteDecision {

    public static final String NO_PROVIDER = "NONE"; // shown when nothing was chosen

    private final PaymentProvider selectedProvider; // null when no provider could take the payment
    private final String reason;
    private final List<String> appliedRules;
    private final boolean fallbackUsed;

    public RouteDecision(PaymentProvider selectedProvider, String reason, List<String> appliedRules,
            boolean fallbackUsed) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A decision always needs a reason.");
        }
        if (fallbackUsed && selectedProvider == null) {
            throw new IllegalArgumentException("Fallback can only be flagged when a provider was chosen.");
        }
        this.selectedProvider = selectedProvider;
        this.reason = reason;
        this.appliedRules = appliedRules != null ? new ArrayList<>(appliedRules) : new ArrayList<>();
        this.fallbackUsed = fallbackUsed;
    }

    public PaymentProvider getSelectedProvider() {
        return selectedProvider;
    }

    // True when a provider was chosen
    public boolean hasProvider() {
        return selectedProvider != null;
    }

    // Provider name for logs, or NONE
    public String getProviderName() {
        if (selectedProvider == null) {
            return NO_PROVIDER;
        }
        return selectedProvider.name();
    }

    public String getReason() {
        return reason;
    }

    public List<String> getAppliedRules() {
        return Collections.unmodifiableList(appliedRules);
    }

    public boolean isFallbackUsed() {
        return fallbackUsed;
    }

    @Override
    public String toString() {
        return "RouteDecision[provider=" + getProviderName() + ", fallback=" + fallbackUsed
                + ", rules=" + appliedRules + ", reason=" + reason + "]";
    }
}