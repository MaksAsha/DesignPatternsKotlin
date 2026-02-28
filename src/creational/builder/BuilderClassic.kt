package creational.builder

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
    override fun toString(): String =
        """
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