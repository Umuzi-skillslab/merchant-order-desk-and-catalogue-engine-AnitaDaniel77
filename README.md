# PayNest Merchant Order Desk and Catalogue Engine

## Overview

PayNest is a lightweight commerce tool for small South African merchants.
Small businesses currently manage orders through spreadsheets and WhatsApp messages,
which breaks down under growth: line totals disagree, staff add duplicate products,
and there is no single reliable way to calculate what a customer owes.

This project solves that by building a minimal commerce kernel in plain Java 21:
products with prices, customers, orders with line items, a printed order summary,
(Capstone 3) one checkout path that accepts any payment rail, and (Capstone 4) a routing
engine that picks a payment provider for each transaction with an explainable reason,
plus a basic risk score.
No frameworks, no database, just solid Java objects a developer can extend later.

## Prerequisites

- Java 21
- Apache Maven 3.9+

## How to Run the Demos

### Order checkout demo (Capstones 1 to 3)

Open your terminal in the project folder and run:

    mvn compile exec:java -Dexec.mainClass="com.paynestsystem.app.PayNestApplication"

This prints the order summary (customer, each product with its quantity and subtotal,
and the grand total in Rand), then checks the order out with a card payment and prints
the payment rail, the amount charged and an order completed line.

To try another rail, change one line in PayNestApplication:
`new CardPayment()` to `new EftPayment()`, `new WalletPayment()` or `new CashOnDeliveryPayment()`.

### Routing and risk demo (Capstone 4)

Compile first, then run RoutingDemo directly (the pom's exec plugin is fixed to the checkout demo):

    mvn compile
    java -cp target/classes com.paynestsystem.app.RoutingDemo

It runs seven scenarios in time order and prints one `[ROUTE]` line for each:

| # | Scenario | Expected result |
|---|---|---|
| 1 | R120.00 at CAPITEC | PROVIDER_B, fallback false |
| 2 | R7500.00 at FNB | PROVIDER_A, risk MEDIUM (amount) |
| 3 | R80.00 at AFRICAN_BANK | no provider, fallback false, reason names the bank |
| 4 | R250.00 at ABSA | PROVIDER_A, fallback true (PROVIDER_B does not support ABSA) |
| 5 | PROVIDER_B switched off, R300.00 at CAPITEC | PROVIDER_A, fallback true (PROVIDER_B unavailable) |
| 6 | Third CAPITEC attempt in 10 minutes | risk MEDIUM (velocity) |
| 7 | Both providers switched off | no provider, fallback false |

## How to Run the Tests

    mvn test

You should see 74 tests pass with no failures. They cover the order model (Capstone 1),
the payment rails and checkout (Capstone 3, including the console messages and the exact
wallet balance), and Capstone 4: Transaction money and validation (including an amount that
rounds to R0.00), RoutingConfig values and validation, provider availability and typed failures,
each rule's predicate and the 500.00 / 500.01 boundary, rule priority, the alphabetical tie-break,
unsupported bank, fallback, provider outages, a later primary rule naming the provider skipped
before it, a custom config that moves the limit to R1000.00 and swaps the providers, Provider C
plugging in, risk amount tiers and velocity (including the window edge), the exact log line
format with risk reasons, and the demo scenarios.

## Project Structure

The code is organised into nine packages:

- domain: the core business objects: Product, Customer, OrderItem, Order, OrderPresenter, Transaction
- service: OrderService creates orders and adds items
- payment: the PaymentMethod interface, the TapToPay ability, AbstractPaymentMethod (parent class), CardPayment, EftPayment, WalletPayment, CashOnDeliveryPayment and PaymentProcessor
- config: RoutingConfig, the one place for every routing and risk threshold, routing target, rule priority and bank list
- providers: PaymentProvider, BasePaymentProvider, ProviderA, ProviderB and the typed failures (ProviderException, ProviderUnavailableException, ProviderRejectedException)
- rules: RoutingRule, RuleType, AbstractRoutingRule, BankSupportRule, AmountRoutingRule, FallbackRule
- routing: RoutingEngine, DefaultRoutingEngine, RouteDecision, DecisionLogger
- risk: RiskEvaluator, BasicRiskEvaluator, RiskLevel, RiskAssessment, TransactionHistory, InMemoryTransactionHistory
- app: PayNestApplication (checkout demo) and RoutingDemo (routing and risk demo)

Class diagrams for the payment layer and the routing layer are in docs/class-diagram.md.
The Capstone 4 design note (rule timeline, decision traces, sample log, trade-offs and where
Provider C plugs in) is in docs/capstone4-design.md.

## Design Decisions

- OrderItem: calculates its own line subtotal so Order just adds them up
- Order: keeps its list of items private and returns an unmodifiable view via getItems(),
  so nothing outside the class can change totals by mutating the returned list
- OrderService: sits between the app and the domain so PayNestApplication stays simple,
  and allocates a unique, incrementing ID to every order it creates
- OrderPresenter: handles printing an order summary to the console, kept separate from
  Order so the domain object stays focused purely on business data and rules
- Prices and totals use BigDecimal instead of double, avoiding floating-point
  rounding errors when doing money calculations
- Product, Customer, OrderItem, and Order fields are all final, since none of
  these values should change after construction
- Invalid quantities and null products are rejected immediately with a clear error
- PaymentMethod: one interface every payment rail implements, so Order.checkout() accepts any rail
- AbstractPaymentMethod: parent class that holds each rail's label and the shared amount check,
  so a new rail only writes how it takes the money
- TapToPay: a separate ability interface, so only card and wallet can tap; EFT and cash on delivery cannot
- PaymentProcessor: the only class that runs a payment, and it only knows the interface
- Order.checkout(): works out the total once and passes it to the chosen rail
- Printing the completion line stays in OrderPresenter, so Order does not print anything
- PaymentMethod stays an interface because it is the contract the checkout depends on, as the
  brief specifies. AbstractPaymentMethod is just code reuse underneath it, so the shared checks
  are written once

## Business Rules

- Line subtotal is unit price multiplied by quantity
- Grand total is the sum of all line subtotals
- Quantities must be greater than zero
- Adding new fields to Product will not require changes to Order or OrderService
- The amount charged at checkout equals order.calculateTotal(), with no discounts
- Every rail has a fixed label (CARD, EFT, WALLET, CASH_ON_DELIVERY) for logs and receipts
- Adding a new rail means one new class (extending AbstractPaymentMethod) plus one wiring line in PayNestApplication
- A wallet payment fails when the amount is above the wallet balance, and the balance goes down
  after a successful payment
- A card needs a 3 digit CVV, which is checked when the card is created and never stored
- Assumption: payments are simulated. A payment succeeds unless the rail's own rule refuses it
  (for example a wallet with too little balance). The payment layer takes a double as the brief
  specifies, so the BigDecimal order total is converted once at checkout (money maths in the
  order stays BigDecimal)

## Routing Rules (Capstone 4)

The rules are written down here so nothing is assumed. Lower priority runs first. When two
rules have the same priority, the rule id decides in alphabetical order. The engine sorts the
rules itself, so the order they are passed in does not matter.

| Priority | Rule id | Stage | Matches when | Target |
|---|---|---|---|---|
| 0 | BANK_SUPPORT | Gate | at least one provider supports the bank | none |
| 10 | SMALL_AMOUNT | Primary | amount <= R500.00 | PROVIDER_B |
| 20 | LARGE_AMOUNT | Primary | amount > R500.00 | PROVIDER_A |
| 100 | FALLBACK | Fallback | the fallback provider supports the bank | PROVIDER_A |

The SMALL_AMOUNT and LARGE_AMOUNT priorities and targets come from RoutingConfig; the table
shows the defaults. Primary priorities must be between 1 and 99, so the gate always runs first
and the fallback always runs last.

How a decision is made:

1. If the gate fails, there is no provider, fallbackUsed is false, and the reason names the bank.
2. Primary rules run in order. The first one that matches and whose provider is registered,
   supports the bank and is available wins. A matching rule whose provider cannot be used is
   recorded as `skipped` and the problem is kept. If a later primary rule wins, its reason also
   names the earlier problem, for example "(skipped earlier: PROVIDER_B is unavailable)".
3. Fallback is only tried when the bank is supported but no primary provider qualified. It sets
   fallbackUsed to true and the reason lists why the primary providers were not used.
4. If the fallback provider cannot be used either, there is no provider and fallbackUsed is false.

Providers are found by name, never by their position in a list, so there is no first-in-list
default. Every decision lists each rule it looked at with `match`, `no-match` or `skipped`.

Configured defaults (RoutingConfig.defaults()):

| Setting | Value |
|---|---|
| Small payment limit | R500.00 (inclusive) |
| Small payments | PROVIDER_B, priority 10 |
| Large payments | PROVIDER_A, priority 20 |
| PROVIDER_A banks | ABSA, CAPITEC, FNB, NEDBANK, STANDARD_BANK, TYMEBANK |
| PROVIDER_B banks | CAPITEC, FNB, TYMEBANK |
| Fallback provider | PROVIDER_A |
| Risk amount tiers | MEDIUM from R5000.00, HIGH from R20000.00 |
| Velocity | 10 minute window, MEDIUM from 3 attempts, HIGH from 5 |

Risk is the higher of the amount tier and the velocity tier, and each tier adds a reason.
Velocity counts this attempt plus earlier attempts for the same bank inside the window
(both edges included). The risk level and its reasons are part of the same audit line as the
decision. Risk does not change the provider.

Each decision is logged as one line, for example:

    [ROUTE] at=2026-12-04T08:03:00Z bank=ABSA amount=R250.00 risk=LOW provider=PROVIDER_A fallback=true rules=[BANK_SUPPORT=match, SMALL_AMOUNT=skipped, LARGE_AMOUNT=no-match, FALLBACK=match] reason="Fallback to PROVIDER_A because PROVIDER_B does not support ABSA" riskReasons="amount R250.00 below R5000.00; 1 attempt(s) for ABSA in 10 min"

Capstone 4 assumptions:

- Bank names are trimmed and stored in capitals, so " capitec " and "CAPITEC" are the same bank
- Money is BigDecimal with two decimals. A double is only accepted at the boundary
  (Transaction.fromDouble) and converted once
- An amount is rounded to cents before it is checked, so anything that rounds to R0.00 is
  rejected and the smallest accepted amount is R0.01
- Providers are simulated: a provider succeeds unless it is switched off (ProviderUnavailableException)
  or does not support the bank (ProviderRejectedException)
- There is no customer or merchant field, so velocity is counted per bank
- History is kept in memory and is lost when the program stops

## Why an interface instead of one big method

A single checkout method would need an if or switch branch for every payment type, so each
new rail means editing code that already works and has been tested. With the PaymentMethod
interface, Order and PaymentProcessor depend on one contract (process this Rand amount, and
describe yourself) and never on CardPayment, EftPayment or WalletPayment. Each rail keeps its
own message and label, so adding BuyNowPayLaterPayment is one new class plus one line in
PayNestApplication. The order total calculation is not touched. It is like a wall socket:
the socket stays the same, and only the plug changes.

## Revision Notes

This project was revised following peer review feedback (thank you, Ngoako Ramokgopa)
to strengthen a few areas beyond the original submission:

- Switched Product, OrderItem, and Order from double to BigDecimal for all price
  and total calculations
- Made all domain object fields final
- Moved order-summary printing out of Order into a dedicated OrderPresenter class
- Added tests confirming getItems() returns a genuinely unmodifiable list, and that
  OrderService allocates unique, incrementing order IDs

Capstone 3 then added the payment layer and checkout flow on top of this model, and
Hilbert's SME session feedback shaped the parent class and the TapToPay ability. His review
then led to the wallet balance rule and the card CVV check, each with its own tests.

Before starting Capstone 4, the Capstone 3 review feedback from Muzi was applied:

- The wallet balance is now BigDecimal, so 1.00 minus 0.10 minus 0.20 leaves exactly 0.70
- Money in payment messages is printed with toPlainString, so it shows R12700.00 on every
  computer instead of R12700,00 on a South African locale
- An order with no items can no longer be checked out
- New tests capture the console and check the exact payment messages for each rail

Capstone 4 also follows Hilbert's clarifications: rules only evaluate a Transaction and the
engine picks the provider, rules are kept separate from the payment methods, there are no
location or merchant fields, every rule is written down above, and providers being down is
handled through the availability switch and the fallback.