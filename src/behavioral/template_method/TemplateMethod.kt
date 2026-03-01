package behavioral.template_method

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
    override fun name() = "Tea"
    override fun brew()           = println("  🍵 Steeping the tea for 3 minutes")
    override fun addCondiments()  = println("  🍋 Adding lemon")
}

class Coffee : HotDrink() {
    override fun name() = "Coffee"
    override fun brew()           = println("  ☕ Dripping coffee through filter")
    override fun addCondiments()  = println("  🥛 Adding milk and sugar")
}

class BlackCoffee : HotDrink() {
    override fun name() = "Black Coffee"
    override fun brew()          = println("  ☕ Dripping coffee through filter")
    override fun addCondiments() = println("  (nothing)")

    // Hook override — skip condiments entirely
    override fun customerWantsCondiments() = false
}

class HotChocolate : HotDrink() {
    override fun name() = "Hot Chocolate"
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