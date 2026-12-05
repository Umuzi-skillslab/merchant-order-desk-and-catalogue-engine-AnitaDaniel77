package com.paynestsystem.providers;

// Base type for every provider failure, so callers can catch them all in one place.
public class ProviderException extends RuntimeException {

    private final String providerName;

    public ProviderException(String providerName, String message) {
        super(providerName + ": " + message);
        this.providerName = providerName;
    }

    public String getProviderName() {
        return providerName;
    }
}