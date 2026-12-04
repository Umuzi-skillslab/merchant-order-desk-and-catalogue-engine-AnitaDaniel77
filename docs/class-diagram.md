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

```mermaid
classDiagram
    class Transaction {
        -amount BigDecimal
        -bank String
        -timestamp Instant
        +fromDouble(double, String, Instant)$ Transaction
    }
    class RoutingConfig {
        +defaults()$ RoutingConfig
        +supportsBank(String provider, String bank) boolean
        +isBankSupportedByAnyProvider(String bank) boolean
    }
    class RoutingEngine {
        <<interface>>
        +route(Transaction) RouteDecision
    }
    class DefaultRoutingEngine {
        -rules List~RoutingRule~
        -providers Map~String,PaymentProvider~
        +route(Transaction) RouteDecision
    }
    class RouteDecision {
        +getProviderName() String
        +getReason() String
        +getAppliedRules() List~String~
        +isFallbackUsed() boolean
    }
    class DecisionLogger {
        +format(Transaction, RouteDecision, RiskAssessment) String
    }
    class RoutingRule {
        <<interface>>
        +id() String
        +priority() int
        +type() RuleType
        +targetProvider() String
        +matches(Transaction) boolean
    }
    class RuleType {
        <<enumeration>>
        GATE
        PRIMARY
        FALLBACK
    }
    class AbstractRoutingRule {
        <<abstract>>
        #config RoutingConfig
    }
    class BankSupportRule
    class AmountRoutingRule {
        +smallPayments(RoutingConfig)$ AmountRoutingRule
        +largePayments(RoutingConfig)$ AmountRoutingRule
    }
    class FallbackRule
    class PaymentProvider {
        <<interface>>
        +name() String
        +isAvailable() boolean
        +supportsBank(String) boolean
        +process(Transaction) boolean
    }
    class BasePaymentProvider {
        <<abstract>>
        +setAvailable(boolean)
    }
    class ProviderA
    class ProviderB
    class ProviderException
    class ProviderUnavailableException
    class ProviderRejectedException
    class RiskEvaluator {
        <<interface>>
        +assess(Transaction) RiskAssessment
    }
    class BasicRiskEvaluator
    class RiskAssessment {
        +getLevel() RiskLevel
        +getReasons() List~String~
    }
    class RiskLevel {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
    }
    class TransactionHistory {
        <<interface>>
        +record(Transaction)
        +countForBank(String, Instant, Instant) int
    }
    class InMemoryTransactionHistory
    class RoutingDemo

    RoutingEngine <|.. DefaultRoutingEngine
    DefaultRoutingEngine o-- RoutingRule
    DefaultRoutingEngine o-- PaymentProvider
    DefaultRoutingEngine ..> RouteDecision : creates
    RoutingRule <|.. AbstractRoutingRule
    AbstractRoutingRule <|-- BankSupportRule
    AbstractRoutingRule <|-- AmountRoutingRule
    AbstractRoutingRule <|-- FallbackRule
    AbstractRoutingRule --> RoutingConfig : reads thresholds
    RoutingRule --> RuleType
    PaymentProvider <|.. BasePaymentProvider
    BasePaymentProvider <|-- ProviderA
    BasePaymentProvider <|-- ProviderB
    BasePaymentProvider ..> ProviderException : throws
    ProviderException <|-- ProviderUnavailableException
    ProviderException <|-- ProviderRejectedException
    RiskEvaluator <|.. BasicRiskEvaluator
    BasicRiskEvaluator --> RoutingConfig
    BasicRiskEvaluator --> TransactionHistory
    BasicRiskEvaluator ..> RiskAssessment : creates
    RiskAssessment --> RiskLevel
    TransactionHistory <|.. InMemoryTransactionHistory
    DecisionLogger ..> RouteDecision
    DecisionLogger ..> RiskAssessment
    RoutingDemo ..> DefaultRoutingEngine
    RoutingDemo ..> BasicRiskEvaluator
    RoutingDemo ..> DecisionLogger
```