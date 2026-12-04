package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;

// Simulated provider B, real behaviour comes in Step 4.
public class ProviderB extends BasePaymentProvider {

    public static final String NAME = "PROVIDER_B"; // the one spelling used everywhere

    @Override
    public boolean process(Transaction transaction) {
        // TODO: Integrate with provider B (auth, idempotency, error mapping)
        return false;
    }
}