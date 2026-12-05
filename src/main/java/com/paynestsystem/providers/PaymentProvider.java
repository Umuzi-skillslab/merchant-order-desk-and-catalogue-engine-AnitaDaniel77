package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;

// A payment rail the engine can send a transaction to.
public interface PaymentProvider {

    // Unique name, used by the engine and in the logs
    String name();

    // True when the provider is switched on and can take payments
    boolean isAvailable();

        // True when this provider can process payments for this bank
    boolean supportsBank(String bank);

    // Processes the payment, throws a ProviderException when it cannot
    boolean process(Transaction transaction);
}

