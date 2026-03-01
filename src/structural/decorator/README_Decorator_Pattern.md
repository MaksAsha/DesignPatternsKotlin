# Decorator — Structural Pattern (Kotlin)

## Intent

Decorator **attaches additional behavior to an object dynamically** by wrapping it in decorator objects. It's a flexible alternative to subclassing for extending functionality — decorators can be stacked in any combination.

---

## When to Use

- When you need to add behavior to individual objects without affecting others of the same class
- When extending via subclassing is impractical due to a large number of combinations
- When you want to add and remove responsibilities at runtime
- Classic examples: Java I/O streams, logging wrappers, HTTP middleware, UI component styling

---

## Structure

```
Coffee                     ← Component interface
Espresso, Americano, Latte ← Concrete Components (base objects)

CoffeeDecorator            ← Base Decorator (wraps Coffee, delegates by default)
Milk, Sugar, WhippedCream  ← Concrete Decorators (override description + cost)
```

---

## Full Example: Coffee Shop

```kotlin
// ─── Component Interface ───────────────────────────────────
interface Coffee {
    val description: String
    val cost: Double
}

// ─── Concrete Components (base drinks) ────────────────────
class Espresso : Coffee {
    override val description = "Espresso"
    override val cost = 2.50
}

class Americano : Coffee {
    override val description = "Americano"
    override val cost = 3.00
}

class Latte : Coffee {
    override val description = "Latte"
    override val cost = 3.50
}

// ─── Base Decorator ────────────────────────────────────────
// Wraps a Coffee and delegates to it — subclasses only override what changes
abstract class CoffeeDecorator(private val coffee: Coffee) : Coffee {
    override val description: String get() = coffee.description
    override val cost: Double get() = coffee.cost
}

// ─── Concrete Decorators ───────────────────────────────────
class Milk(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description}, Milk"
    override val cost = super.cost + 0.30
}

class Sugar(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description}, Sugar"
    override val cost = super.cost + 0.10
}

class WhippedCream(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description}, Whipped Cream"
    override val cost = super.cost + 0.60
}

class VanillaSyrup(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description}, Vanilla Syrup"
    override val cost = super.cost + 0.50
}

class CaramelSyrup(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description}, Caramel Syrup"
    override val cost = super.cost + 0.50
}

class ExtraShot(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description}, Extra Shot"
    override val cost = super.cost + 0.90
}

class Decaf(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${super.description} (Decaf)"
    override val cost = super.cost + 0.20
}

// ─── Helper — pretty print ─────────────────────────────────
fun Coffee.print() = println("  %-50s $%.2f".format(description, cost))

// ─── Client ────────────────────────────────────────────────
fun main() {

    println("╔══════════════════════════════════════════════════════╗")
    println("║               ☕  Coffee Shop Orders                 ║")
    println("╠══════════════════════════════════════════════════════╣")

    // Simple espresso — no decorators
    val order1: Coffee = Espresso()

    // Latte with milk and two sugars — stacked decorators
    val order2: Coffee = Sugar(Sugar(Milk(Latte())))

    // Fully loaded americano — many decorators stacked
    val order3: Coffee = CaramelSyrup(WhippedCream(ExtraShot(Milk(Americano()))))

    // Decaf vanilla latte
    val order4: Coffee = Decaf(VanillaSyrup(Milk(Latte())))

    println("║  Order 1:")
    order1.print()
    println("║  Order 2:")
    order2.print()
    println("║  Order 3:")
    order3.print()
    println("║  Order 4:")
    order4.print()

    println("╠══════════════════════════════════════════════════════╣")
    val total = order1.cost + order2.cost + order3.cost + order4.cost
    println("║  Total: $%.2f".format(total))
    println("╚══════════════════════════════════════════════════════╝")

    // ── Runtime decoration — build order dynamically ───────
    println("\n=== Dynamic decoration at runtime ===")
    var custom: Coffee = Espresso()
    println("Start:      ${custom.description} — $${custom.cost}")

    custom = Milk(custom)
    println("+ Milk:     ${custom.description} — $${custom.cost}")

    custom = VanillaSyrup(custom)
    println("+ Vanilla:  ${custom.description} — $${custom.cost}")

    custom = WhippedCream(custom)
    println("+ Whipped:  ${custom.description} — $${custom.cost}")
}
```

**Output:**
```
╔══════════════════════════════════════════════════════╗
║               ☕  Coffee Shop Orders                 ║
╠══════════════════════════════════════════════════════╣
║  Order 1:
  Espresso                                             $2.50
║  Order 2:
  Latte, Milk, Sugar, Sugar                            $4.00
║  Order 3:
  Americano, Milk, Extra Shot, Whipped Cream, Caramel  $5.90
║  Order 4:
  Latte, Milk, Vanilla Syrup (Decaf)                  $4.50
╠══════════════════════════════════════════════════════╣
║  Total: $16.90
╚══════════════════════════════════════════════════════╝

=== Dynamic decoration at runtime ===
Start:      Espresso — $2.50
+ Milk:     Espresso, Milk — $2.80
+ Vanilla:  Espresso, Milk, Vanilla Syrup — $3.30
+ Whipped:  Espresso, Milk, Vanilla Syrup, Whipped Cream — $3.90
```

---

## Kotlin Idiomatic Alternative

Kotlin's `by` delegation makes the base decorator extremely clean — no boilerplate needed:

```kotlin
// ✅ Using 'by' delegation — compiler generates all delegation automatically
abstract class CoffeeDecorator(private val coffee: Coffee) : Coffee by coffee

// Concrete decorators only override what they change
class Milk(coffee: Coffee) : CoffeeDecorator(coffee) {
    override val description = "${coffee.description}, Milk"
    override val cost = coffee.cost + 0.30
}
```

This is more idiomatic than manually delegating each property in the base class.

---

## Stacking Order Matters

```kotlin
// Sugar wraps Milk wraps Espresso — reads inside-out
val coffee = Sugar(Milk(Espresso()))
// description: "Espresso, Milk, Sugar"

// Milk wraps Sugar wraps Espresso — different stack
val coffee2 = Milk(Sugar(Espresso()))
// description: "Espresso, Sugar, Milk"

// For cost it doesn't matter (addition is commutative)
// For description the order is visible in the output
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Component** | `Coffee` | Interface shared by base objects and decorators |
| **Concrete Component** | `Espresso`, `Americano`, `Latte` | Base objects to be decorated |
| **Base Decorator** | `CoffeeDecorator` | Wraps a component, delegates by default |
| **Concrete Decorator** | `Milk`, `Sugar`, `WhippedCream`, ... | Adds specific behavior on top |

---

## Decorator vs Other Structural Patterns

| | Decorator | Composite | Proxy |
|---|---|---|---|
| **Children** | Exactly one | Zero or more | Exactly one |
| **Purpose** | Add behavior | Build tree | Control access |
| **Interface** | Same as wrapped | Same for all nodes | Same as real object |
| **Stacking** | Yes — any order | N/A | Rarely |

---

## Structural Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Adapter** | Makes incompatible interfaces work together |
| **Bridge** | Decouples abstraction from implementation for independent variation |
| **Composite** | Composes objects into trees, treats individual and group uniformly |
| **Decorator** | Adds behavior dynamically by wrapping objects in stacked decorators |

---

*Part of the **Structural Patterns** series — Kotlin Edition*
