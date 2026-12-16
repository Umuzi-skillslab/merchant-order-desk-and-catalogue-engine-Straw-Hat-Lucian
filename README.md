# Merchant Engine

A small order-desk and catalogue engine: customers place orders made up of
products drawn from a catalogue, the total is calculated for them, and the
order is paid through a choice of payment rails (card, EFT, wallet and
buy-now-pay-later). A routing engine then decides which payment provider
handles a payment and gives it a risk level.

## Project structure

```
src/main/java/com/merchant/
  app/       PayNestApplication.java   - entry point, wires everything together
  domain/    Customer, Product, Order, OrderItem, ProductCatalogue
  payment/   PaymentMethod, Refundable, PaymentProcessor,
             CardPayment, EftPayment, WalletPayment, BuyNowPayLaterPayment
  service/   OrderService

src/main/java/com/paynestsystem/
  config/     RoutingConfig
  domain/     Transaction
  providers/  PaymentProvider, BasePaymentProvider, ProviderA, ProviderB
  risk/       RiskEvaluator, BasicRiskEvaluator, RiskLevel, TransactionHistory
  routing/    RoutingEngine, DefaultRoutingEngine, RouteDecision,
              DecisionLogger, RoutingDemo
  rules/      RoutingRule, AbstractRoutingRule, BankSupportRule,
              AmountRoutingRule, FallbackRule

src/test/java/com/merchant/
  domain/    ProductTest, OrderTest, ProductCatalogueTest
  payment/   PaymentMethodTest
  service/   OrderServiceTest

src/test/java/com/paynestsystem/
  routing/   DefaultRoutingEngineTest, DecisionLoggerTest
  risk/      BasicRiskEvaluatorTest
  rules/     AmountRoutingRuleTest, BankSupportRuleTest, FallbackRuleTest
```

## Design decisions

**Domain vs. service vs. presentation**
`Order`, `Product`, `OrderItem`, `Customer` and `ProductCatalogue` hold only
data and the rules that protect their own consistency (e.g. an `Order` won't
accept a negative quantity). They know nothing about printing the order
summary. The one exception is `Order#checkout`, which prints the completion
line because the Capstone 3 brief asks for it.

`OrderService` orchestrates operations that need more than one domain object
at once - for example, adding a product to an order by looking it up in the
catalogue, so callers never need to reach into the catalogue's internals
directly - and owns printing the order summary, so those `System.out` calls
stay out of the domain layer.

`PayNestApplication.main()` only wires objects together. It builds the
catalogue and customer, then loops over every payment rail, creating an order
and checking it out for each one. It has no business or formatting logic of
its own.

**Payments: interfaces and polymorphism**
I made `PaymentMethod` an interface so `Order` never has to know which payment
rail it is dealing with. Every rail promises two things:
`processPayment(double amount)` and `getPaymentType()`. `Order#checkout` works
out the total once and hands that same amount to whatever `PaymentMethod` it
is given, so the amount charged always matches `calculateTotal()`.

*Why interfaces beat one big method.* If checkout was one big method full of
`if (type == "CARD") ... else if (type == "EFT") ...`, I would have to open it
and edit it every time a new rail was added, and each edit could break a rail
that already works. The same messages would also be repeated in every branch.
With an interface, each rail (`CardPayment`, `EftPayment`, `WalletPayment`,
`BuyNowPayLaterPayment`) looks after itself and `Order` only knows the
contract. To add a new rail I write one new class and add it to the list in
the demo. I did exactly that with `BuyNowPayLaterPayment`, and `Order` did not
change.

`PaymentProcessor` takes any `PaymentMethod` and an amount, runs the payment
and prints success or failure, so those messages are written once for every
rail.

**Refunds: a second, smaller interface**
Not every rail can give money back, so I made `Refundable` a separate
interface instead of forcing a refund method onto every rail. `CardPayment`
and `WalletPayment` implement it. `EftPayment` and `BuyNowPayLaterPayment` do
not. `Order#refundableCheckout` only accepts a `Refundable`, so Java enforces
the rule and there is no `if` on the rail type. In the demo I use
`instanceof` and a cast to ask a rail "can you refund?". That asks about an
ability, not about one specific rail.

**Wallet: a rule of its own**
Not every rule belongs in the shared code. `PaymentProcessor` refuses any
amount of R0 or less for every rail, but only a wallet has a balance, so
`WalletPayment` enforces its own rule: it holds a balance, declines a payment
bigger than that balance (printing "insufficient funds") and returns `false`
so the order is not completed. A successful payment takes the amount out of
the balance, and a refund puts it back. A negative starting balance is
rejected in the constructor. `Order` does not know any of this, because it
only sees a `PaymentMethod` that answered `true` or `false`.

**Validation**
All domain constructors and mutating methods (`Order.addItem`,
`ProductCatalogue.addProduct`) validate fail-fast: invalid input throws
`IllegalArgumentException` immediately rather than being silently ignored or
printed to the console.

Checkout and payments work the same way. A missing payment method throws
`IllegalArgumentException`, and checking out an empty order throws
`IllegalStateException`. Amounts of R0 or less are refused for both payments
and refunds. I put those amount checks in `PaymentProcessor`, so every rail is
protected by one copy and none of them repeats that check. Rules that belong
to one rail only, like the wallet balance, live inside that rail.

**Money**
Prices and totals use `BigDecimal` instead of `double`, since floating point
binary types are not safe for currency arithmetic (repeated addition of
`double` values can drift by fractions of a cent). `PaymentMethod` takes a
`double` because the Capstone 3 brief says so, so `Order#checkout` converts
the `BigDecimal` total with `doubleValue()` at that one point.

**Encapsulation**
`Order.getItems()` and `ProductCatalogue.getProducts()` return
`Collections.unmodifiableList(...)` views. Callers can read the list but
can't mutate the domain object's internal state through the getter.

**Equality**
`Product.equals()`/`hashCode()` are based on product ID, so products
representing "the same catalogue entry" compare equal even if two `Product`
instances were constructed separately (useful once products can be
looked up, merged, or de-duplicated).

## Routing and risk (Capstone 4)

A payment attempt is a `Transaction` with an amount, a bank and a time.
`DefaultRoutingEngine` picks Provider A or Provider B for it and keeps a list
of the rules it checked. The routing skeleton came in its own package,
`com.paynestsystem`, so I left it there and didn't move it into `com.merchant`.

Provider A takes FNB, ABSA, NEDBANK and CAPITEC. Provider B takes CAPITEC, FNB
and STANDARD BANK.

**Rule order.** Lowest number runs first.
- 10: `BankSupportRule`, one for each provider
- 20: `AmountRoutingRule`, Provider A only (R1000.00 or less counts as small)
- 90: `FallbackRule`, only looked at if nobody qualified

These three numbers are set in `RoutingConfig` (`setRulePriorities`). The demo
and the tests read them from there, so the order can be changed in one place.

A provider is used if all its rules match and it is up. A provider with no
rules is never used. Provider A is the cheap one, so it only takes small
amounts. Provider B has no amount rule, so it takes any amount at its banks.
The engine won't start if a provider is missing from `providerPriority`.

The fallback rule is only checked if no provider qualifies, so it doesn't
matter where it sits in the list. The bank is also checked first. If no
provider supports it, nothing is chosen, even if a provider has no bank rule.
I also check each provider's banks in the config, so a provider with no bank
rule can't be picked for a bank it doesn't take.

**Tie-break.** If both providers qualify, the first one in `providerPriority`
wins, so A. The reason says that priority picked it.
There is a test that reverses `providerPriority` and checks that B wins, so
the winner follows the config and not the order the providers were passed in.

**Unsupported bank vs fallback.** These are different.
- If the bank is in neither list, nothing is chosen, `fallbackUsed` is false
  and the reason names the bank.
- If the bank is supported but no provider qualifies, the fallback is used,
  `fallbackUsed` is true and the reason says why nobody qualified, including
  the rule that turned each provider away. The fallback goes to the first
  available provider that supports the bank.

A provider that is down never qualifies. The trail notes it as
`Availability:ProviderA unavailable`, and if another provider is chosen the
reason says who was passed over and why. If every provider that supports the
bank is down, the fallback still kicks in but no provider is chosen.

**Risk.** `BasicRiskEvaluator` is LOW under R5000.00, MEDIUM from R5000.00 and
HIGH from R20000.00. If the same bank had 3 or more payments in the 10 minutes
before this one, the level goes up one step (HIGH stays HIGH).
`TransactionHistory` keeps the past payments. `evaluate` only reads it, and
the caller records the payment after it has been scored.

All the numbers (the R1000.00 limit, the bank lists, the risk amounts, the 10
minutes, the 3 payments and the rule priorities) are in `RoutingConfig`. I made
them up. Changing one of them makes a test fail.

`ProviderA` and `ProviderB` succeed while they are up and fail while they are
switched off with `setAvailable(false)`. The provider-down tests use that.

**Three examples**
- R500.00 from FNB. Rules checked: BankSupport:ProviderA matched,
  BankSupport:ProviderB matched, SmallAmount:ProviderA matched. Both qualify,
  so ProviderA wins on priority. `fallbackUsed` false, risk LOW.
- R5000.00 from ABSA. Rules checked: BankSupport:ProviderA matched,
  BankSupport:ProviderB did not match, SmallAmount:ProviderA did not match,
  then Fallback matched. Nobody qualified but ABSA is supported, so the
  fallback goes to ProviderA. `fallbackUsed` true, risk MEDIUM.
- R500.00 from FNB with Provider A switched off. Both providers match their
  rules, but ProviderA is down, so the trail adds `Availability:ProviderA
  unavailable`. ProviderB is the only one that qualifies and the reason says
  ProviderA was passed over. `fallbackUsed` false, risk LOW.


**Sample output** from `RoutingDemo`. `DecisionLogger` prints one line per
decision, with the transaction time, bank, amount, risk, provider, fallback
flag, the rules checked in order and the reason:

```
[RouteDecision] time=2026-12-16T06:46:40.095340500Z bank=FNB amount=500.00 risk=LOW provider=ProviderA fallback=false rules=[BankSupport:ProviderA matched, BankSupport:ProviderB matched, SmallAmount:ProviderA matched] reason=Matched ProviderA, ProviderB; selected ProviderA by priority
[RouteDecision] time=2026-12-16T06:46:40.095340500Z bank=TYMEBANK amount=500.00 risk=LOW provider=none fallback=false rules=[BankSupport:ProviderA did not match, BankSupport:ProviderB did not match, SmallAmount:ProviderA matched] reason=Unsupported bank: TYMEBANK
[RouteDecision] time=2026-12-16T06:46:40.095340500Z bank=ABSA amount=5000.00 risk=MEDIUM provider=ProviderA fallback=true rules=[BankSupport:ProviderA matched, BankSupport:ProviderB did not match, SmallAmount:ProviderA did not match, Fallback matched] reason=Fallback to ProviderA (ProviderA (failed SmallAmount:ProviderA), ProviderB (does not support ABSA))
[RouteDecision] time=2026-12-16T06:46:40.109339500Z bank=FNB amount=500.00 risk=LOW provider=ProviderB fallback=false rules=[BankSupport:ProviderA matched, BankSupport:ProviderB matched, SmallAmount:ProviderA matched, Availability:ProviderA unavailable] reason=ProviderB was the only provider that qualified; passed over: ProviderA (unavailable)```
```

**Adding a Provider C.** I would write the `ProviderC` class, add its name to
`providerPriority`, add its banks to the config and add its rules to the list
the engine gets. The engine, the existing rules and the evaluator stay the
same.

**Trade-offs**
- The fallback ignores the R1000.00 limit. ABSA only works with Provider A, so
  I'd rather the payment goes through than gets refused.
- The history is only in memory, so it resets every run.

## Running the app

Requires Java 21 and Maven.

```
mvn compile exec:java
```

This runs `com.merchant.app.PayNestApplication`. It builds a small catalogue
and a customer, then creates one order for each payment rail (card, EFT,
wallet and buy-now-pay-later). For each order it prints the summary and total,
then pays for it. Card and wallet go through the refundable checkout. The demo
wallet starts with R20000, which is enough to pay the R15900.00 order.

To try a different set of rails, change the list in `PayNestApplication`:

```java
List<PaymentMethod> methods = List.of(new CardPayment(), new EftPayment(),
        new WalletPayment(20000), new BuyNowPayLaterPayment());
```

To see the routing demo, run `RoutingDemo` in IntelliJ. It routes four
payments (a low amount, an unsupported bank, a fallback and one with Provider A
switched off) and prints one log line for each.

## Running the tests

```
mvn clean test
```

Result of `mvn clean test` on 16 December 2026:

```
Results:
[INFO] 
[INFO] Tests run: 77, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  5.399 s
[INFO] Finished at: 2026-12-16T08:50:41+02:00
[INFO] ------------------------------------------------------------------------
```

Test coverage includes:
- Line and grand totals across single and multiple items
- Empty order behaviour (total of zero, empty item list)
- Duplicate products added as separate order lines
- Fail-fast validation: zero/negative quantity, null product, negative
  price, blank name, invalid IDs, null customer
- Unmodifiable list getters (`Order.getItems()`, `ProductCatalogue.getProducts()`)
- Catalogue lookup by ID, including the not-found case
- `OrderService` orchestration (adding a looked-up product to an order,
  rejecting an unknown product ID)
- Checkout with card, EFT, wallet and buy-now-pay-later through one list of
  `PaymentMethod`
- The amount charged equals the order total, using a fake rail that records
  the amount it receives
- Failed payments make checkout fail
- Rejection of a missing payment method, an empty order, and amounts of R0 or
  less (payments and refunds)
- Refunds for card and wallet, and EFT confirmed as not refundable
- A R500 wallet declines a R600 order and keeps its money
- Wallet balance goes down after a payment and back up after a refund
- Routing: low amount goes to Provider A by priority, unsupported bank gets
  no provider and no fallback, supported bank with no qualifying provider
  uses the fallback
- Reversing `providerPriority` makes Provider B win the tie-break
- The R1000.00 limit counts as small and R1000.01 does not
- Large FNB payment goes to Provider B, Provider A down sends it to B, and
  everything down gives a fallback with no provider
- The reason for a single qualified provider says who was passed over, and the
    trail records a provider that is down
- The audit trail lists the rules in priority order, and changing the
  priorities in `RoutingConfig` changes that order
- Raising or lowering the small amount limit in `RoutingConfig` changes the
  decision
- An unsupported bank is refused even when a provider has no bank rule, and a
  provider with no bank rule can't be picked for a bank it doesn't take
- The fallback reason names the rule that turned each provider away
- The log line includes the transaction time, bank, provider and fallback flag
- AmountRoutingRule`, `BankSupportRule` and `FallbackRule` on their own,
    including the R1000.00 boundary and an unsupported bank
- Risk either side of each threshold, and the 3 payments in 10 minutes rule
  (older payments, other banks and the payment itself don't count)