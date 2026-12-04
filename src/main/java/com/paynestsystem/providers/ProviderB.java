package com.paynestsystem.providers;

import com.paynestsystem.config.RoutingConfig;

// Simulated provider B: the cheaper rail for small payments, fewer banks.
public class ProviderB extends BasePaymentProvider {

    public static final String NAME = "PROVIDER_B"; // the one spelling used everywhere

    public ProviderB(RoutingConfig config) {
        super(NAME, config.getSupportedBanks(NAME));
    }
}