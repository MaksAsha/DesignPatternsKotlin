package creational.builder

// Kotlin's built-in "builder" — no extra classes needed
data class Computer2(
    val cpu: String,
    val ram: String = "16GB DDR4",
    val storage: String = "512GB SSD",
    val gpu: String? = null,
    val hasWifi: Boolean = false
)

// Clean, readable, type-safe
val pc = Computer2(
    cpu = "Intel Core i9",
    ram = "32GB DDR5",
    gpu = "RTX 4090",
    hasWifi = true
)