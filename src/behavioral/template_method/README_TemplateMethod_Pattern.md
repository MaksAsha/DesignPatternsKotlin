# Template Method — Behavioral Pattern (Kotlin)

## Intent

Template Method defines the **skeleton of an algorithm** in a base class, deferring some steps to subclasses. Subclasses can override specific steps without changing the overall algorithm structure.

---

## When to Use

- When you have an algorithm with invariant parts and variable parts
- When you want to avoid code duplication across similar classes
- When you want to control which parts subclasses can change
- Classic examples: data parsers, report generators, game loops, build pipelines

---

## Three Types of Steps

```kotlin
abstract class HotDrink {

    // 1. Fixed step — implemented here, not overridable
    private fun boilWater() = println("Boiling water")

    // 2. Abstract step — subclass MUST implement
    abstract fun brew()

    // 3. Hook — subclass MAY override (has default behavior)
    open fun customerWantsCondiments() = true
}
```

---

## Structure

```
HotDrink                  ← Abstract Class
    ├── prepare()          ← Template Method (final — skeleton)
    ├── boilWater()        ← Fixed step (private)
    ├── pourInCup()        ← Fixed step (private)
    ├── brew()             ← Abstract step (must override)
    ├── addCondiments()    ← Abstract step (must override)
    └── customerWantsCondiments() ← Hook (optional override)

Tea                        ← Concrete Class
Coffee                     ← Concrete Class
BlackCoffee                ← Concrete Class
HotChocolate               ← Concrete Class
```

---

## Full Example: Preparing Hot Drinks

```kotlin
// ─── Abstract Class with Template Method ──────────────────
abstract class HotDrink {

    // Template method — defines the algorithm skeleton
    // Final so subclasses can't change the order of steps
    fun prepare() {
        boilWater()
        brew()
        pourInCup()
        if (customerWantsCondiments()) {
            addCondiments()
        }
        println("✅ ${name()} is ready!\n")
    }

    // ── Fixed steps — same for all drinks ─────────────────
    private fun boilWater() = println("  🔥 Boiling water")
    private fun pourInCup() = println("  🫗 Pouring into cup")

    // ── Abstract steps — subclasses must implement ─────────
    abstract fun brew()
    abstract fun addCondiments()
    abstract fun name(): String

    // ── Hook — subclasses can override (optional step) ─────
    open fun customerWantsCondiments() = true
}

// ─── Concrete Classes ──────────────────────────────────────
class Tea : HotDrink() {
    override fun name()          = "Tea"
    override fun brew()          = println("  🍵 Steeping the tea for 3 minutes")
    override fun addCondiments() = println("  🍋 Adding lemon")
}

class Coffee : HotDrink() {
    override fun name()          = "Coffee"
    override fun brew()          = println("  ☕ Dripping coffee through filter")
    override fun addCondiments() = println("  🥛 Adding milk and sugar")
}

class BlackCoffee : HotDrink() {
    override fun name()          = "Black Coffee"
    override fun brew()          = println("  ☕ Dripping coffee through filter")
    override fun addCondiments() = println("  (nothing)")

    // Hook override — skip condiments entirely
    override fun customerWantsCondiments() = false
}

class HotChocolate : HotDrink() {
    override fun name()          = "Hot Chocolate"
    override fun brew()          = println("  🍫 Dissolving chocolate powder")
    override fun addCondiments() = println("  🍦 Adding whipped cream and marshmallows")
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val drinks = listOf(Tea(), Coffee(), BlackCoffee(), HotChocolate())

    drinks.forEach { drink ->
        println("── Preparing ${drink.name()} ──────────────────")
        drink.prepare()
    }
}
```

**Output:**
```
── Preparing Tea ──────────────────
  🔥 Boiling water
  🍵 Steeping the tea for 3 minutes
  🫗 Pouring into cup
  🍋 Adding lemon
✅ Tea is ready!

── Preparing Coffee ──────────────────
  🔥 Boiling water
  ☕ Dripping coffee through filter
  🫗 Pouring into cup
  🥛 Adding milk and sugar
✅ Coffee is ready!

── Preparing Black Coffee ──────────────────
  🔥 Boiling water
  ☕ Dripping coffee through filter
  🫗 Pouring into cup
✅ Black Coffee is ready!

── Preparing Hot Chocolate ──────────────────
  🔥 Boiling water
  🍫 Dissolving chocolate powder
  🫗 Pouring into cup
  🍦 Adding whipped cream and marshmallows
✅ Hot Chocolate is ready!
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Abstract Class** | `HotDrink` | Defines template method and fixed steps |
| **Template Method** | `prepare()` | Skeleton of the algorithm — calls all steps in order |
| **Abstract Step** | `brew()`, `addCondiments()` | Must be implemented by subclasses |
| **Hook** | `customerWantsCondiments()` | Optional override — has sensible default |
| **Concrete Class** | `Tea`, `Coffee`, `BlackCoffee`, `HotChocolate` | Implements variable steps |

---

## Template Method vs Strategy

Both patterns deal with varying algorithms, but differently:

| | Template Method | Strategy |
|---|---|---|
| **Mechanism** | Inheritance | Composition |
| **Algorithm** | Skeleton in base class | Fully encapsulated in strategy |
| **Variation** | Override specific steps | Swap entire algorithm |
| **Flexibility** | Less — tied to class hierarchy | More — swap at runtime |

```kotlin
// Template Method — subclass overrides steps
class Tea : HotDrink() {
    override fun brew() = println("Steeping tea")
}

// Strategy — inject the algorithm
val tea = DrinkMaker(brewStrategy = { println("Steeping tea") })
```

---

## Behavioral Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |
| **Command** | Encapsulates a request as an object with undo/redo support |
| **Iterator** | Sequentially accesses elements without exposing collection internals |
| **Mediator** | Centralizes communication between objects to reduce coupling |
| **Memento** | Saves and restores object state without breaking encapsulation |
| **Observer** | Notifies all subscribers automatically when subject state changes |
| **State** | Changes object behavior when internal state changes |
| **Strategy** | Selects algorithm at runtime by swapping interchangeable strategies |
| **Template Method** | Defines algorithm skeleton, defers variable steps to subclasses |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
