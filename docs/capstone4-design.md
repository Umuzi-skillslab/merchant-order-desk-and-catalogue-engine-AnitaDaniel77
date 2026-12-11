# Capstone 4 Design Note: Smart Rails Selection and Transaction Risk

## Goal

Every PayNest transaction (amount, bank, timestamp) must be sent to the right payment
provider for a reason we can explain, and scored for risk. The engine never guesses:
it either picks a provider by name with a reason, or returns no provider with a reason.

A transaction amount is rounded to cents (two decimals, half up) before it is checked, so an
amount such as R0.004 that rounds to R0.00 is rejected. The smallest accepted amount is R0.01.

## Rule priority timeline

Rules are sorted once when the engine is built. Lower priority number runs first.
If two rules share a priority, the rule id decides in alphabetical order.
The order rules are passed in makes no difference.

| Priority | Rule id | Stage | Question | Target |
|---|---|---|---|---|
| 0 | BANK_SUPPORT | Gate | Does any provider support this bank? | none |
| 10 | SMALL_AMOUNT | Primary | Is the amount <= R500.00? | PROVIDER_B |
| 20 | LARGE_AMOUNT | Primary | Is the amount > R500.00? | PROVIDER_A |
| 100 | FALLBACK | Fallback | Does the fallback provider support this bank? | PROVIDER_A |

The priorities and targets of SMALL_AMOUNT and LARGE_AMOUNT are not written in the rule. They
come from `RoutingConfig` (small payment provider and priority, large payment provider and
priority); the table shows the defaults. A primary priority must be between 1 and 99, so a
primary rule can never run before the gate (0) or after the fallback (100). The gate and
fallback keep fixed priorities because their stage already decides when they run.

The engine checks in three stages, in this order:

1. Gate: if no provider supports the bank, stop. No provider, fallback false, the reason names the bank.
2. Primary: try SMALL_AMOUNT, then LARGE_AMOUNT. The first one that matches and has a usable provider wins.
3. Fallback: only if the bank is supported but no primary provider could be used. PROVIDER_A, fallback true.
   If PROVIDER_A cannot be used either, there is no provider and fallback is false.

A primary rule that matches is only used if its provider is registered, supports the bank
and is available. Otherwise it is recorded as `skipped` and the problem is kept. If a later
primary rule then wins, its reason ends with the earlier problem, for example
"BETA routes to PROVIDER_A (skipped earlier: PROVIDER_B is unavailable)". If no primary rule
wins, the problems become the fallback reason. Every rule the engine looks at is recorded as
`match`, `no-match` or `skipped`, in order, in `RouteDecision.appliedRules`.

All thresholds, routing targets, priorities and bank lists live in `RoutingConfig.defaults()`:
small payment limit R500.00, small payments to PROVIDER_B at priority 10, large payments to
PROVIDER_A at priority 20, PROVIDER_A banks (ABSA, CAPITEC, FNB, NEDBANK, STANDARD_BANK,
TYMEBANK), PROVIDER_B banks (CAPITEC, FNB, TYMEBANK), fallback PROVIDER_A, risk amounts
R5000.00 and R20000.00, velocity window 10 minutes with 3 attempts for MEDIUM and 5 for HIGH.

## Decision trace 1: R250.00 at ABSA (fallback)

1. BANK_SUPPORT: ABSA is in PROVIDER_A's list, so `match`.
2. SMALL_AMOUNT: R250.00 <= R500.00 matches, but PROVIDER_B does not support ABSA, so `skipped`.
3. LARGE_AMOUNT: R250.00 is not > R500.00, so `no-match`.
4. FALLBACK: PROVIDER_A supports ABSA and is available, so `match`.

Result: PROVIDER_A, fallbackUsed true, reason "Fallback to PROVIDER_A because PROVIDER_B
does not support ABSA".

## Decision trace 2: R80.00 at AFRICAN_BANK (unsupported bank)

1. BANK_SUPPORT: no provider lists AFRICAN_BANK, so `no-match`. Routing stops here.

Result: no provider, fallbackUsed false, reason "Bank AFRICAN_BANK is not supported: bank must
be supported by at least one provider". Fallback is never tried, because fallback only applies
to a supported bank.

## Sample log (from RoutingDemo)

```
[ROUTE] at=2026-12-04T08:00:00Z bank=CAPITEC amount=R120.00 risk=LOW provider=PROVIDER_B fallback=false rules=[BANK_SUPPORT=match, SMALL_AMOUNT=match] reason="amount <= R500.00 routes to PROVIDER_B" riskReasons="amount R120.00 below R5000.00; 1 attempt(s) for CAPITEC in 10 min"
[ROUTE] at=2026-12-04T08:02:00Z bank=AFRICAN_BANK amount=R80.00 risk=LOW provider=NONE fallback=false rules=[BANK_SUPPORT=no-match] reason="Bank AFRICAN_BANK is not supported: bank must be supported by at least one provider" riskReasons="amount R80.00 below R5000.00; 1 attempt(s) for AFRICAN_BANK in 10 min"
[ROUTE] at=2026-12-04T08:03:00Z bank=ABSA amount=R250.00 risk=LOW provider=PROVIDER_A fallback=true rules=[BANK_SUPPORT=match, SMALL_AMOUNT=skipped, LARGE_AMOUNT=no-match, FALLBACK=match] reason="Fallback to PROVIDER_A because PROVIDER_B does not support ABSA" riskReasons="amount R250.00 below R5000.00; 1 attempt(s) for ABSA in 10 min"
[ROUTE] at=2026-12-04T08:06:00Z bank=CAPITEC amount=R90.00 risk=MEDIUM provider=PROVIDER_A fallback=true rules=[BANK_SUPPORT=match, SMALL_AMOUNT=skipped, LARGE_AMOUNT=no-match, FALLBACK=match] reason="Fallback to PROVIDER_A because PROVIDER_B is unavailable" riskReasons="amount R90.00 below R5000.00; 3 attempt(s) for CAPITEC in 10 min >= 3"
[ROUTE] at=2026-12-04T08:08:00Z bank=FNB amount=R150.00 risk=LOW provider=NONE fallback=false rules=[BANK_SUPPORT=match, SMALL_AMOUNT=skipped, LARGE_AMOUNT=no-match, FALLBACK=skipped] reason="No provider available: PROVIDER_B is unavailable; PROVIDER_A is unavailable" riskReasons="amount R150.00 below R5000.00; 2 attempt(s) for FNB in 10 min"
```

One line per decision, `key=value` pairs in a fixed order, so the log can be searched
(for example every `fallback=true` or every `provider=NONE`). The line is the audit record:
it holds the risk level and the reasons for it (`riskReasons`), so nothing about the decision
is printed anywhere else.

## Risk

`BasicRiskEvaluator` returns the higher of two tiers, each with a reason.
The amount tier is MEDIUM from R5000.00 and HIGH from R20000.00.
The velocity tier counts this attempt plus earlier attempts for the same bank in the last
10 minutes from `TransactionHistory`: 3 or more is MEDIUM, 5 or more is HIGH.
Both window edges count. The risk level and every risk reason are written into the same
audit line as the routing decision. Risk does not change the provider choice.

## Trade-offs

- Rules only answer yes or no and the engine chooses the provider. This keeps rules small and
  testable, but the engine holds the stage logic (gate, primary, fallback).
- Providers are looked up by name in a map, never by list position, so there is no silent
  first-in-list default. The cost is that a rule pointing to an unregistered provider is only
  caught when routing (recorded as `skipped` with "is not registered").
- Velocity is grouped by bank because the brief has no customer or merchant field. In a real
  system it would be per customer or card, otherwise busy banks look risky.
- History is in memory, so it is lost when the program stops. `TransactionHistory` is an
  interface, so a database version can replace it without touching the evaluator.
- Routing policy (which provider takes small and large payments, and in which order) is passed
  into `RoutingConfig`, so changing it is a config change, not a code change. The cost is a
  long constructor (twelve values); a builder would read better if more settings are added.
- Fallback is a single provider. A list of fallbacks would need a documented order of its own.
- Availability is a simple switch. Real providers need timeouts, retries and an idempotency key
  (a unique id per transaction, which Transaction does not have yet) so a retried payment is
  not charged twice.

## Where Provider C plugs in

1. Add `PROVIDER_C` and its bank list to the map in `RoutingConfig`.
2. Add `ProviderC extends BasePaymentProvider` with a `NAME` constant.
3. Add a rule that targets `ProviderC.NAME` with a priority in a free gap between 1 and 99
   (for example 15), and register the provider and rule where the engine is built (`RoutingDemo`).

`DefaultRoutingEngine` does not change. The test
`providerCPlugsInWithAConfigEntryAndOneRule` proves this with a test-only Provider C.