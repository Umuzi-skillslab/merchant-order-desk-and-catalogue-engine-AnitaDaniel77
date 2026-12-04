package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;

// Simulated provider A, real behaviour comes in Step 4.
public class ProviderA extends BasePaymentProvider {

    public static final String NAME = "PROVIDER_A"; // the one spelling used everywhere

    @Override
    public boolean process(Transaction transaction) {
        // TODO: Integrate with provider A (auth, idempotency, error mapping)
        return false;
    }
}