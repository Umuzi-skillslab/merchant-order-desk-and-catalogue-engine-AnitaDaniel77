package com.paynestsystem.routing;

import com.paynestsystem.domain.Transaction;

// Chooses a payment provider for a transaction by running the routing rules.
public interface RoutingEngine {

    // Returns the decision: provider (or none), reason, rules applied in order, fallback flag
    RouteDecision route(Transaction transaction);
}