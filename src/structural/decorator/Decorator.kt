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
    println("Start: ${custom.description} — $${custom.cost}")

    custom = Milk(custom)
    println("+ Milk: ${custom.description} — $${custom.cost}")

    custom = VanillaSyrup(custom)
    println("+ Vanilla: ${custom.description} — $${custom.cost}")

    custom = WhippedCream(custom)
    println("+ Whipped Cream: ${custom.description} — $${custom.cost}")
}