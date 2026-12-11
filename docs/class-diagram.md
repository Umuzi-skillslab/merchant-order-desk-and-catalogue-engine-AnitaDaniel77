# PayNest class diagram (Capstone 3: payments)

```mermaid
classDiagram
    class PaymentMethod {
        <<interface>>
        +processPayment(double amount) boolean
        +getPaymentType() String
    }
    class TapToPay {
        <<interface>>
        +tapToPay(double amount) boolean
    }
    class AbstractPaymentMethod {
        <<abstract>>
        -paymentType String
        +getPaymentType() String
        #checkAmount(double amount)
        #rand(double amount) String
    }
    class CardPayment
    class EftPayment
    class WalletPayment
    class CashOnDeliveryPayment
    class PaymentProcessor {
        +processPayment(PaymentMethod method, double amount) boolean
    }
    class Order {
        +calculateTotal() BigDecimal
        +checkout(PaymentMethod paymentMethod) boolean
    }
    class OrderItem
    class Product
    class Customer

    PaymentMethod <|.. AbstractPaymentMethod
    AbstractPaymentMethod <|-- CardPayment
    AbstractPaymentMethod <|-- EftPayment
    AbstractPaymentMethod <|-- WalletPayment
    AbstractPaymentMethod <|-- CashOnDeliveryPayment
    TapToPay <|.. CardPayment
    TapToPay <|.. WalletPayment
    Order ..> PaymentMethod : accepts
    Order ..> PaymentProcessor : uses
    PaymentProcessor ..> PaymentMethod : calls
    Order "1" o-- "*" OrderItem
    OrderItem --> Product
    Order --> Customer
```

# PayNest class diagram (Capstone 4: routing and risk)

Only two kinds of arrow are used:

- dotted arrow (`<|..`): the class implements the interface
- solid arrow (`<|--`): the class extends the parent class

```mermaid
classDiagram
    class RoutingEngine {
        <<interface>>
    }
    class RoutingRule {
        <<interface>>
    }
    class PaymentProvider {
        <<interface>>
    }
    class RiskEvaluator {
        <<interface>>
    }
    class TransactionHistory {
        <<interface>>
    }

    RoutingEngine <|.. DefaultRoutingEngine
    RoutingRule <|.. AbstractRoutingRule
    AbstractRoutingRule <|-- BankSupportRule
    AbstractRoutingRule <|-- AmountRoutingRule
    AbstractRoutingRule <|-- FallbackRule
    PaymentProvider <|.. BasePaymentProvider
    BasePaymentProvider <|-- ProviderA
    BasePaymentProvider <|-- ProviderB
    ProviderException <|-- ProviderUnavailableException
    ProviderException <|-- ProviderRejectedException
    RiskEvaluator <|.. BasicRiskEvaluator
    TransactionHistory <|.. InMemoryTransactionHistory
```

How the pieces work together (in words, no arrows):

- DefaultRoutingEngine holds the rules and the providers. It runs the rules and returns a RouteDecision.
- Every rule reads its thresholds, target provider and priority from RoutingConfig.
- BasicRiskEvaluator reads RoutingConfig and TransactionHistory and returns a RiskAssessment.
- DecisionLogger turns a Transaction, RouteDecision and RiskAssessment (level and reasons) into one log line.
- RoutingDemo builds all of this and runs the scenarios.