package com.paynestsystem.providers;

// Thrown when a provider is up but refuses this transaction.
public class ProviderRejectedException extends ProviderException {

    public ProviderRejectedException(String providerName, String reason) {
        super(providerName, "rejected, " + reason);
    }
}