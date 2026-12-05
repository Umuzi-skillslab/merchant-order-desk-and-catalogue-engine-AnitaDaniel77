package com.paynestsystem.providers;

import com.paynestsystem.config.RoutingConfig;

// Simulated provider A: the wide-coverage rail and the configured fallback.
public class ProviderA extends BasePaymentProvider {

    public static final String NAME = "PROVIDER_A"; // the one spelling used everywhere

    public ProviderA(RoutingConfig config) {
        super(NAME, config.getSupportedBanks(NAME));
    }
}