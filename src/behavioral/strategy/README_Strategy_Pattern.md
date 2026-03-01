# Strategy — Behavioral Pattern (Kotlin)

## Intent

Strategy defines a family of algorithms, encapsulates each one, and makes them **interchangeable**. The client can switch algorithms at runtime without changing the code that uses them.

---

## When to Use

- When you want to switch algorithms at runtime
- When you have multiple variants of an algorithm
- When you want to eliminate conditionals that select behavior
- Classic examples: sorting, payment methods, compression, routing, discounts

---

## Structure

```
SortStrategy              ← Strategy interface
BubbleSort                ← Concrete Strategy
QuickSort                 ← Concrete Strategy
MergeSort                 ← Concrete Strategy
Sorter                    ← Context

DiscountStrategy          ← Strategy interface
NoDiscount                ← Concrete Strategy
PercentageDiscount        ← Concrete Strategy
FixedDiscount             ← Concrete Strategy
BuyTwoGetOneFree          ← Concrete Strategy
ShoppingCart              ← Context
```

---

## Example 1: Sort Strategies

```kotlin
// ─── Strategy Interface ────────────────────────────────────
interface SortStrategy {
    fun sort(data: MutableList<Int>): List<Int>
    val name: String
}

// ─── Concrete Strategies ───────────────────────────────────
class BubbleSort : SortStrategy {
    override val name = "Bubble Sort"
    override fun sort(data: MutableList<Int>): List<Int> {
        val list = data.toMutableList()
        for (i in list.indices) {
            for (j in 0 until list.size - i - 1) {
                if (list[j] > list[j + 1]) {
                    val temp = list[j]
                    list[j] = list[j + 1]
                    list[j + 1] = temp
                }
            }
        }
        return list
    }
}

class QuickSort : SortStrategy {
    override val name = "Quick Sort"
    override fun sort(data: MutableList<Int>): List<Int> {
        if (data.size <= 1) return data
        val pivot  = data[data.size / 2]
        val left   = data.filter { it < pivot }
        val middle = data.filter { it == pivot }
        val right  = data.filter { it > pivot }
        return sort(left.toMutableList()) + middle + sort(right.toMutableList())
    }
}

class MergeSort : SortStrategy {
    override val name = "Merge Sort"
    override fun sort(data: MutableList<Int>): List<Int> {
        if (data.size <= 1) return data
        val mid   = data.size / 2
        val left  = sort(data.subList(0, mid).toMutableList())
        val right = sort(data.subList(mid, data.size).toMutableList())
        return merge(left, right)
    }

    private fun merge(left: List<Int>, right: List<Int>): List<Int> {
        val result = mutableListOf<Int>()
        var i = 0; var j = 0
        while (i < left.size && j < right.size) {
            if (left[i] <= right[j]) result.add(left[i++])
            else result.add(right[j++])
        }
        result.addAll(left.subList(i, left.size))
        result.addAll(right.subList(j, right.size))
        return result
    }
}

// ─── Context ───────────────────────────────────────────────
class Sorter(private var strategy: SortStrategy) {

    fun setStrategy(strategy: SortStrategy) {
        println("  Switching to: ${strategy.name}")
        this.strategy = strategy
    }

    fun sort(data: MutableList<Int>): List<Int> {
        println("  Sorting with ${strategy.name}: $data")
        return strategy.sort(data).also { println("  Result: $it") }
    }
}

fun main() {
    val data   = mutableListOf(64, 34, 25, 12, 22, 11, 90)
    val sorter = Sorter(BubbleSort())

    sorter.sort(data.toMutableList())
    sorter.setStrategy(QuickSort())
    sorter.sort(data.toMutableList())
    sorter.setStrategy(MergeSort())
    sorter.sort(data.toMutableList())
}
```

**Output:**
```
  Sorting with Bubble Sort: [64, 34, 25, 12, 22, 11, 90]
  Result: [11, 12, 22, 25, 34, 64, 90]
  Switching to: Quick Sort
  Sorting with Quick Sort: [64, 34, 25, 12, 22, 11, 90]
  Result: [11, 12, 22, 25, 34, 64, 90]
  Switching to: Merge Sort
  Sorting with Merge Sort: [64, 34, 25, 12, 22, 11, 90]
  Result: [11, 12, 22, 25, 34, 64, 90]
```

---

## Example 2: Discount Strategies

```kotlin
// ─── Strategy Interface ────────────────────────────────────
interface DiscountStrategy {
    fun apply(price: Double): Double
    val description: String
}

// ─── Concrete Strategies ───────────────────────────────────
class NoDiscount : DiscountStrategy {
    override val description = "No discount"
    override fun apply(price: Double) = price
}

class PercentageDiscount(private val percent: Double) : DiscountStrategy {
    override val description = "$percent% off"
    override fun apply(price: Double) = price * (1 - percent / 100)
}

class FixedDiscount(private val amount: Double) : DiscountStrategy {
    override val description = "$$amount off"
    override fun apply(price: Double) = maxOf(0.0, price - amount)
}

class BuyTwoGetOneFree : DiscountStrategy {
    override val description = "Buy 2 get 1 free"
    override fun apply(price: Double) = price * (2.0 / 3.0)
}

// ─── Context ───────────────────────────────────────────────
class ShoppingCart(private var discountStrategy: DiscountStrategy = NoDiscount()) {

    private val items = mutableListOf<Pair<String, Double>>()

    fun addItem(name: String, price: Double) = items.add(name to price)

    fun setDiscount(strategy: DiscountStrategy) {
        discountStrategy = strategy
    }

    fun checkout() {
        val subtotal = items.sumOf { it.second }
        val total    = discountStrategy.apply(subtotal)
        val saved    = subtotal - total

        println("  ┌─── Cart ──────────────────────────┐")
        items.forEach { (name, price) ->
            println("  │ %-25s ${"$%.2f".format(price)}".format(name))
        }
        println("  ├───────────────────────────────────┤")
        println("  │ Subtotal:  ${"$%.2f".format(subtotal)}")
        println("  │ Discount:  ${discountStrategy.description}")
        if (saved > 0) println("  │ You save:  ${"$%.2f".format(saved)}")
        println("  │ Total:     ${"$%.2f".format(total)}")
        println("  └───────────────────────────────────┘")
    }
}

fun main() {
    val cart = ShoppingCart()
    cart.addItem("Kotlin Book",         49.99)
    cart.addItem("Mechanical Keyboard", 129.99)
    cart.addItem("USB Hub",             29.99)

    println("── No discount ──")
    cart.checkout()

    println("\n── 20% off ──")
    cart.setDiscount(PercentageDiscount(20.0))
    cart.checkout()

    println("\n── \$30 off ──")
    cart.setDiscount(FixedDiscount(30.0))
    cart.checkout()

    println("\n── Buy 2 get 1 free ──")
    cart.setDiscount(BuyTwoGetOneFree())
    cart.checkout()
}
```

**Output:**
```
── No discount ──
  │ Subtotal:  $209.97
  │ Discount:  No discount
  │ Total:     $209.97

── 20% off ──
  │ Subtotal:  $209.97
  │ Discount:  20.0% off
  │ You save:  $41.99
  │ Total:     $167.98

── Buy 2 get 1 free ──
  │ Subtotal:  $209.97
  │ Discount:  Buy 2 get 1 free
  │ You save:  $70.00
  │ Total:     $139.98
```

---

## Kotlin Idiomatic Alternative

In Kotlin, simple strategies can be replaced with **function types** — no interfaces needed:

```kotlin
// Instead of a Strategy interface — just use a function type
class Sorter(private var strategy: (MutableList<Int>) -> List<Int>) {

    fun sort(data: MutableList<Int>) = strategy(data)

    fun setStrategy(strategy: (MutableList<Int>) -> List<Int>) {
        this.strategy = strategy
    }
}

// Usage — lambdas as strategies
val sorter = Sorter { it.sorted() }
sorter.sort(mutableListOf(5, 3, 1, 4, 2))

sorter.setStrategy { it.sortedDescending() }
sorter.sort(mutableListOf(5, 3, 1, 4, 2))
```

Use **interfaces** when strategies have multiple methods or carry state. Use **lambdas** for simple single-method strategies.

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Strategy** | `SortStrategy`, `DiscountStrategy` | Interface defining the algorithm |
| **Concrete Strategy** | `BubbleSort`, `PercentageDiscount`, ... | Specific algorithm implementation |
| **Context** | `Sorter`, `ShoppingCart` | Uses a strategy, allows swapping at runtime |

---

## Strategy vs State

| | Strategy | State |
|---|---|---|
| **Who switches** | Client chooses explicitly | State/context switches automatically |
| **Awareness** | Strategies are independent | States know about each other |
| **Purpose** | Select algorithm | Model state machine |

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

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
