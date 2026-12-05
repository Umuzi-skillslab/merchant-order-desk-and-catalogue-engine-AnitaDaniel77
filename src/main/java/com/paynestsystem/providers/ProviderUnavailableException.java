package com.paynestsystem.providers;

// Thrown when a provider is switched off and cannot take payments.
public class ProviderUnavailableException extends ProviderException {

    public ProviderUnavailableException(String providerName) {
        super(providerName, "provider is unavailable");
    }
}