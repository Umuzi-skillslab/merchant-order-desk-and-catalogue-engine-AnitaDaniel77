# Capstone 4 Revision Report

This file records every change made after the Capstone 4 review, so a reviewer can check each
point against a commit and a test. The changes were discussed with Hilbert Muchatibaya (SME)
before the resubmission, and each change is its own commit.

Tests before the revision: 70. Tests after: 74. All pass (`mvn clean test`).

## Changes

| # | Review point | What changed | Commit | Proof |
|---|---|---|---|---|
| 1 | An amount such as R0.004 passed the "greater than zero" check and was then rounded to R0.00 | `Transaction` rounds to cents first and checks the rounded value. R0.004 is rejected and R0.005 becomes R0.01 | e3a9053 | `TransactionTest.amountThatRoundsToZeroCentsIsRejected` |
| 2 | When a later primary rule won, the reason did not say why an earlier primary provider was skipped | The winning reason now ends with "(skipped earlier: ...)". With the default rules the amount ranges cannot overlap, so this shows with custom rules, and Hilbert confirmed adding it is correct | 3dab42d | `DefaultRoutingEngineTest.laterPrimaryWinReasonAlsoNamesEarlierSkippedProvider` |
| 3 | Risk reasons were printed on a separate console line, which is not part of the audit record | `DecisionLogger` writes `riskReasons="..."` into the same `[ROUTE]` line, and the separate print in `RoutingDemo` was removed | fc35216 | `DecisionLoggerTest.riskLevelAndRiskReasonsArePartOfTheAuditLine` and `everyRiskReasonIsKeptInTheAuditLine` |
| 4 | Routing policy (Provider B for small, Provider A for large, priorities 10 and 20) was written inside `AmountRoutingRule` | The small and large payment providers and priorities are now `RoutingConfig` values, validated on creation (provider must be configured, priority between 1 and 99) | b18b95e | `RoutingConfigTest.defaultsHoldTheDocumentedValues` and `invalidConfigIsRejected` |
| 5 | Every routing test used the default config, so nothing proved the engine follows a different config | New test with the limit moved to R1000.00 and the providers swapped, checking R1000.00, R1000.01 and the same R400 payment under both configs | d9faade | `DefaultRoutingEngineTest.customConfigMovesTheLimitAndSwapsTheProviders` |
| 6 | The design note had to match the code | README, design note and class diagram notes updated: rounding rule, skipped-earlier reason, risk reasons in the sample log, config-driven priorities, new trade-off, 74 tests | c01dca2 | `docs/capstone4-design.md`, `README.md` |

A small follow-up commit fixed the indentation on four pasted lines. It has no behaviour change.

## How to check

```
mvn clean test
java -cp target/classes com.paynestsystem.app.RoutingDemo
```

Every `[ROUTE]` line in the demo now ends with `riskReasons="..."`, for example scenario 6:

```
[ROUTE] at=2026-12-04T08:06:00Z bank=CAPITEC amount=R90.00 risk=MEDIUM provider=PROVIDER_A fallback=true rules=[BANK_SUPPORT=match, SMALL_AMOUNT=skipped, LARGE_AMOUNT=no-match, FALLBACK=match] reason="Fallback to PROVIDER_A because PROVIDER_B is unavailable" riskReasons="amount R90.00 below R5000.00; 3 attempt(s) for CAPITEC in 10 min >= 3"
```

## Still out of scope

- Transactions have no idempotency key, so a retried payment could be charged twice. This is
  noted in the design note trade-offs.
- Velocity is counted per bank because the brief has no customer field.