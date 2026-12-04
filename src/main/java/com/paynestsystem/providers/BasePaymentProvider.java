package com.paynestsystem.providers;

import com.paynestsystem.domain.Transaction;
import java.util.Set;

// Shared simulation for every provider: a name, its banks and an on/off switch.
public abstract class BasePaymentProvider implements PaymentProvider {

    private final String name;
    private final Set<String> supportedBanks;
    private boolean available = true; // every provider starts switched on

    protected BasePaymentProvider(String name, Set<String> supportedBanks) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Provider name is required.");
        }
        if (supportedBanks == null) {
            throw new IllegalArgumentException("Supported banks are required.");
        }
        this.name = name;
        this.supportedBanks = Set.copyOf(supportedBanks);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

        @Override
    public boolean supportsBank(String bank) {
        return supportedBanks.contains(bank);
    }

    // The toggle used by tests and the demo to simulate an outage
    public void setAvailable(boolean available) {
        this.available = available;
    }

    @Override
    public boolean process(Transaction transaction) {
        if (!available) {
            throw new ProviderUnavailableException(name);
        }
                if (!supportsBank(transaction.getBank())) {
            throw new ProviderRejectedException(name, transaction.getBank() + " is not supported");
        }
        return true; // simulated success
    }

    @Override
    public String toString() {
        return name;
    }
}