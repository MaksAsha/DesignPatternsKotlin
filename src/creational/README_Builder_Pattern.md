# Builder — Creational Pattern (Kotlin)

## Intent

Builder separates the **construction** of a complex object from its **representation**. Instead of a massive constructor with many parameters, you build the object step by step, keeping the process readable and flexible.

---

## When to Use

- When a constructor would have too many parameters (telescoping constructor problem)
- When some parameters are optional and combinations vary widely
- When construction requires multiple steps or validation between steps
- When you want reusable "recipes" for building common configurations (via Director)

---

## Structure

```
ComputerBuilder          ← Builder interface (declares all set* steps)
DesktopComputerBuilder   ← Concrete Builder (holds state, returns self via apply{})

ComputerDirector         ← Director (optional — encapsulates predefined recipes)

Computer                 ← Product (assembled and returned by build())
```

---

## Full Example: Building a Computer

```kotlin
// ─── Product ───────────────────────────────────────────────
data class Computer(
    val cpu: String,
    val ram: String,
    val storage: String,
    val gpu: String?,
    val coolingSystem: String,
    val powerSupply: String,
    val hasWifi: Boolean,
    val hasBluetooth: Boolean
) {
    override fun toString(): String = """
        ┌─── Computer Configuration ──────────────┐
        │ CPU:            $cpu
        │ RAM:            $ram
        │ Storage:        $storage
        │ GPU:            ${gpu ?: "Integrated"}
        │ Cooling:        $coolingSystem
        │ Power Supply:   $powerSupply
        │ WiFi:           ${if (hasWifi) "Yes" else "No"}
        │ Bluetooth:      ${if (hasBluetooth) "Yes" else "No"}
        └─────────────────────────────────────────┘
    """.trimIndent()
}

// ─── Builder Interface ─────────────────────────────────────
interface ComputerBuilder {
    fun setCpu(cpu: String): ComputerBuilder
    fun setRam(ram: String): ComputerBuilder
    fun setStorage(storage: String): ComputerBuilder
    fun setGpu(gpu: String): ComputerBuilder
    fun setCoolingSystem(cooling: String): ComputerBuilder
    fun setPowerSupply(psu: String): ComputerBuilder
    fun setWifi(enabled: Boolean): ComputerBuilder
    fun setBluetooth(enabled: Boolean): ComputerBuilder
    fun build(): Computer
}

// ─── Concrete Builder ──────────────────────────────────────
class DesktopComputerBuilder : ComputerBuilder {

    // Sensible defaults so not every field is required
    private var cpu: String = "Intel Core i5"
    private var ram: String = "16GB DDR4"
    private var storage: String = "512GB SSD"
    private var gpu: String? = null
    private var coolingSystem: String = "Air Cooling"
    private var powerSupply: String = "550W"
    private var hasWifi: Boolean = false
    private var hasBluetooth: Boolean = false

    override fun setCpu(cpu: String)               = apply { this.cpu = cpu }
    override fun setRam(ram: String)               = apply { this.ram = ram }
    override fun setStorage(storage: String)       = apply { this.storage = storage }
    override fun setGpu(gpu: String)               = apply { this.gpu = gpu }
    override fun setCoolingSystem(cooling: String) = apply { this.coolingSystem = cooling }
    override fun setPowerSupply(psu: String)       = apply { this.powerSupply = psu }
    override fun setWifi(enabled: Boolean)         = apply { this.hasWifi = enabled }
    override fun setBluetooth(enabled: Boolean)    = apply { this.hasBluetooth = enabled }

    override fun build(): Computer {
        require(cpu.isNotBlank()) { "CPU must be specified" }
        require(ram.isNotBlank()) { "RAM must be specified" }
        return Computer(cpu, ram, storage, gpu, coolingSystem, powerSupply, hasWifi, hasBluetooth)
    }
}

// ─── Director ──────────────────────────────────────────────
// Director knows how to build specific well-known configurations.
// It's optional — client can use the builder directly without it.
class ComputerDirector(private val builder: ComputerBuilder) {

    fun buildOfficePC(): Computer = builder
        .setCpu("Intel Core i5-13400")
        .setRam("16GB DDR4")
        .setStorage("512GB SSD")
        .setCoolingSystem("Air Cooling")
        .setPowerSupply("450W")
        .setWifi(true)
        .setBluetooth(true)
        .build()

    fun buildGamingPC(): Computer = builder
        .setCpu("Intel Core i9-14900K")
        .setRam("32GB DDR5")
        .setStorage("2TB NVMe SSD")
        .setGpu("NVIDIA RTX 4090")
        .setCoolingSystem("360mm Liquid Cooling")
        .setPowerSupply("1000W 80+ Gold")
        .setWifi(true)
        .setBluetooth(true)
        .build()

    fun buildBudgetPC(): Computer = builder
        .setCpu("AMD Ryzen 3 3200G")
        .setRam("8GB DDR4")
        .setStorage("256GB SSD")
        .setCoolingSystem("Stock Cooler")
        .setPowerSupply("350W")
        .build()
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    // Using Director for predefined configurations
    val director = ComputerDirector(DesktopComputerBuilder())

    println("=== Office PC ===")
    println(director.buildOfficePC())

    println("\n=== Gaming PC ===")
    println(director.buildGamingPC())

    println("\n=== Budget PC ===")
    println(director.buildBudgetPC())

    // Using Builder directly for a custom configuration
    println("\n=== Custom Workstation ===")
    val customPC = DesktopComputerBuilder()
        .setCpu("AMD Ryzen 9 7950X")
        .setRam("64GB DDR5 ECC")
        .setStorage("4TB NVMe SSD")
        .setGpu("NVIDIA RTX A4000")
        .setCoolingSystem("240mm Liquid Cooling")
        .setPowerSupply("850W 80+ Platinum")
        .setWifi(true)
        .build()

    println(customPC)
}
```

**Output:**
```
=== Office PC ===
┌─── Computer Configuration ──────────────┐
│ CPU:            Intel Core i5-13400
│ RAM:            16GB DDR4
│ Storage:        512GB SSD
│ GPU:            Integrated
│ Cooling:        Air Cooling
│ Power Supply:   450W
│ WiFi:           Yes
│ Bluetooth:      Yes
└─────────────────────────────────────────┘

=== Gaming PC ===
┌─── Computer Configuration ──────────────┐
│ CPU:            Intel Core i9-14900K
│ RAM:            32GB DDR5
│ Storage:        2TB NVMe SSD
│ GPU:            NVIDIA RTX 4090
│ Cooling:        360mm Liquid Cooling
│ Power Supply:   1000W 80+ Gold
│ WiFi:           Yes
│ Bluetooth:      Yes
└─────────────────────────────────────────┘

=== Budget PC ===
┌─── Computer Configuration ──────────────┐
│ CPU:            AMD Ryzen 3 3200G
│ RAM:            8GB DDR4
│ Storage:        256GB SSD
│ GPU:            Integrated
│ Cooling:        Stock Cooler
│ Power Supply:   350W
│ WiFi:           No
│ Bluetooth:      No
└─────────────────────────────────────────┘

=== Custom Workstation ===
┌─── Computer Configuration ──────────────┐
│ CPU:            AMD Ryzen 9 7950X
│ RAM:            64GB DDR5 ECC
│ Storage:        4TB NVMe SSD
│ GPU:            NVIDIA RTX A4000
│ Cooling:        240mm Liquid Cooling
│ Power Supply:   850W 80+ Platinum
│ WiFi:           Yes
│ Bluetooth:      No
└─────────────────────────────────────────┘
```

---

## Key Roles Explained

| Role | Class | Responsibility |
|---|---|---|
| **Product** | `Computer` | The complex object being built |
| **Builder** | `ComputerBuilder` | Interface declaring all construction steps |
| **Concrete Builder** | `DesktopComputerBuilder` | Implements steps, holds state, returns `self` via `apply{}` |
| **Director** | `ComputerDirector` | Encapsulates predefined build recipes (optional) |
| **Client** | `main()` | Chooses builder and director, triggers construction |

---

## Kotlin Idiomatic Alternative

Kotlin's `data class` with named parameters and default values often **replaces** the full Builder pattern for simpler cases:

```kotlin
// Kotlin's built-in "builder" — no extra classes needed
data class Computer(
    val cpu: String,
    val ram: String = "16GB DDR4",
    val storage: String = "512GB SSD",
    val gpu: String? = null,
    val hasWifi: Boolean = false
)

// Clean, readable, and type-safe at the call site
val pc = Computer(
    cpu = "Intel Core i9",
    ram = "32GB DDR5",
    gpu = "RTX 4090",
    hasWifi = true
)
```

> Use the **classic Builder** when construction involves validation logic, multiple steps, or a Director with predefined configurations. Use **data class defaults** for simpler objects.

---

## Builder vs Other Creational Patterns

| | Builder | Factory Method | Abstract Factory |
|---|---|---|---|
| **Focus** | How an object is constructed step by step | Which class to instantiate | Which family of objects to create |
| **Result** | One complex object | One object | Multiple related objects |
| **Control** | Client or Director controls steps | Subclass decides the type | Factory decides the whole family |
| **Optional steps** | Yes — set only what you need | No | No |

---

*Part of the **Creational Patterns** series — Kotlin Edition*
