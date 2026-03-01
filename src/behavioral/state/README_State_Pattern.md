# State — Behavioral Pattern (Kotlin)

## Intent

State allows an object to **change its behavior when its internal state changes**. Instead of giant `when/if` chains, each state is encapsulated in a separate class.

---

## When to Use

- When object behavior depends on its state and must change at runtime
- When you have large `when/if` blocks that check object state
- When state transitions have their own logic that should be encapsulated
- Classic examples: traffic lights, vending machines, order status, TCP connections, UI components

---

## Without State Pattern

```kotlin
// ❌ Without State — giant when chain, hard to extend
class TrafficLight {
    private var state = "RED"

    fun change() {
        when (state) {
            "RED"    -> { println("🔴 Stop!"); state = "GREEN" }
            "GREEN"  -> { println("🟢 Go!");   state = "YELLOW" }
            "YELLOW" -> { println("🟡 Slow!"); state = "RED" }
        }
    }
}
// Adding a new state = modifying this class
// 3 states = manageable. 10 states = nightmare
```

---

## Structure

```
TrafficLightState         ← State interface
RedState                  ← Concrete State
GreenState                ← Concrete State
YellowState               ← Concrete State
TrafficLight              ← Context (delegates behavior to current state)

VendingMachineState       ← State interface
IdleState                 ← Concrete State
HasMoneyState             ← Concrete State
DispensingState           ← Concrete State
VendingMachine            ← Context
```

---

## Example 1: Traffic Light

```kotlin
// ─── State Interface ───────────────────────────────────────
interface TrafficLightState {
    fun next(light: TrafficLight)
    fun display()
}

// ─── Context ───────────────────────────────────────────────
class TrafficLight {
    private var state: TrafficLightState = RedState()

    fun change() {
        state.display()
        state.next(this)
    }

    fun setState(state: TrafficLightState) {
        this.state = state
    }
}

// ─── Concrete States ───────────────────────────────────────
class RedState : TrafficLightState {
    override fun display() = println("🔴 RED    — Stop!")
    override fun next(light: TrafficLight) = light.setState(GreenState())
}

class GreenState : TrafficLightState {
    override fun display() = println("🟢 GREEN  — Go!")
    override fun next(light: TrafficLight) = light.setState(YellowState())
}

class YellowState : TrafficLightState {
    override fun display() = println("🟡 YELLOW — Slow down!")
    override fun next(light: TrafficLight) = light.setState(RedState())
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val light = TrafficLight()
    repeat(6) { light.change() }
}
```

**Output:**
```
🔴 RED    — Stop!
🟢 GREEN  — Go!
🟡 YELLOW — Slow down!
🔴 RED    — Stop!
🟢 GREEN  — Go!
🟡 YELLOW — Slow down!
```

---

## Example 2: Vending Machine

```kotlin
// ─── State Interface ───────────────────────────────────────
interface VendingMachineState {
    fun insertCoin(machine: VendingMachine)
    fun selectProduct(machine: VendingMachine, product: String)
    fun dispense(machine: VendingMachine)
    val name: String
}

// ─── Context ───────────────────────────────────────────────
class VendingMachine {
    var state: VendingMachineState = IdleState()
    var balance: Double = 0.0
    var selectedProduct: String = ""
    val products = mutableMapOf("Cola" to 1.50, "Chips" to 1.00, "Water" to 0.75)

    fun insertCoin(amount: Double) {
        balance += amount
        println("\n💰 Inserted $$amount (balance: $$balance)")
        state.insertCoin(this)
    }

    fun selectProduct(product: String) {
        println("🎯 Selected: $product")
        state.selectProduct(this, product)
    }

    fun dispense() {
        state.dispense(this)
    }

    fun setState(state: VendingMachineState) {
        println("  [State] ${this.state.name} → ${state.name}")
        this.state = state
    }

    fun printStatus() = println("  Status: ${state.name} | Balance: $$balance")
}

// ─── Concrete States ───────────────────────────────────────
class IdleState : VendingMachineState {
    override val name = "IDLE"

    override fun insertCoin(machine: VendingMachine) {
        machine.setState(HasMoneyState())
    }

    override fun selectProduct(machine: VendingMachine, product: String) =
        println("  ❌ Please insert coin first")

    override fun dispense(machine: VendingMachine) =
        println("  ❌ No coin inserted")
}

class HasMoneyState : VendingMachineState {
    override val name = "HAS_MONEY"

    override fun insertCoin(machine: VendingMachine) =
        println("  ✅ Coin added to balance")

    override fun selectProduct(machine: VendingMachine, product: String) {
        val price = machine.products[product]
        when {
            price == null           -> println("  ❌ Product not found")
            machine.balance < price -> println("  ❌ Insufficient funds (need $$price)")
            else -> {
                machine.selectedProduct = product
                machine.setState(DispensingState())
                machine.dispense()
            }
        }
    }

    override fun dispense(machine: VendingMachine) =
        println("  ❌ Please select a product first")
}

class DispensingState : VendingMachineState {
    override val name = "DISPENSING"

    override fun insertCoin(machine: VendingMachine) =
        println("  ⏳ Please wait — dispensing in progress")

    override fun selectProduct(machine: VendingMachine, product: String) =
        println("  ⏳ Please wait — dispensing in progress")

    override fun dispense(machine: VendingMachine) {
        val product = machine.selectedProduct
        val price   = machine.products[product]!!
        val change  = machine.balance - price

        println("  🥤 Dispensing: $product")
        if (change > 0) println("  💵 Change: $${"%.2f".format(change)}")

        machine.balance = 0.0
        machine.selectedProduct = ""
        machine.setState(IdleState())
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val vm = VendingMachine()
    vm.printStatus()

    println("\n── Try selecting without coin ──")
    vm.selectProduct("Cola")

    println("\n── Insert coin and buy ──")
    vm.insertCoin(1.00)
    vm.insertCoin(0.50)
    vm.selectProduct("Cola")
    vm.printStatus()

    println("\n── Not enough money ──")
    vm.insertCoin(1.00)
    vm.selectProduct("Cola")   // need $1.50, have $1.00

    println("\n── Add more and buy with change ──")
    vm.insertCoin(0.75)
    vm.selectProduct("Cola")   // $1.75 total, Cola $1.50 → change $0.25
    vm.printStatus()
}
```

**Output:**
```
  Status: IDLE | Balance: $0.0

── Try selecting without coin ──
🎯 Selected: Cola
  ❌ Please insert coin first

── Insert coin and buy ──
💰 Inserted $1.0 (balance: $1.0)
  [State] IDLE → HAS_MONEY
💰 Inserted $0.5 (balance: $1.5)
  ✅ Coin added to balance
🎯 Selected: Cola
  [State] HAS_MONEY → DISPENSING
  🥤 Dispensing: Cola
  [State] DISPENSING → IDLE
  Status: IDLE | Balance: $0.0

── Not enough money ──
💰 Inserted $1.0 (balance: $1.0)
  [State] IDLE → HAS_MONEY
🎯 Selected: Cola
  ❌ Insufficient funds (need $1.5)

── Add more and buy with change ──
💰 Inserted $0.75 (balance: $1.75)
  ✅ Coin added to balance
🎯 Selected: Cola
  [State] HAS_MONEY → DISPENSING
  🥤 Dispensing: Cola
  💵 Change: $0.25
  [State] DISPENSING → IDLE
  Status: IDLE | Balance: $0.0
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **State** | `TrafficLightState`, `VendingMachineState` | Interface defining behavior per state |
| **Concrete State** | `RedState`, `IdleState`, `HasMoneyState`, ... | Implements behavior for one specific state |
| **Context** | `TrafficLight`, `VendingMachine` | Delegates behavior to current state, holds `setState()` |

---

## State vs Strategy

Both patterns look similar structurally — both delegate to an interchangeable object. The difference is intent:

| | State | Strategy |
|---|---|---|
| **Who changes it** | State changes itself (or context) | Client chooses the strategy |
| **Awareness** | States know about each other | Strategies are independent |
| **Purpose** | Model state machine transitions | Select algorithm at runtime |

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

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
