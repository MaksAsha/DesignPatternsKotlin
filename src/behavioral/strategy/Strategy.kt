package behavioral.strategy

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
        val pivot = data[data.size / 2]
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

// ─── Second Example: Discount Strategy ────────────────────
interface DiscountStrategy {
    fun apply(price: Double): Double
    val description: String
}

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

// ─── Client ────────────────────────────────────────────────
fun main() {

    println("════ Sort Strategies ═══════════════════════════")
    val data   = mutableListOf(64, 34, 25, 12, 22, 11, 90)
    val sorter = Sorter(BubbleSort())

    sorter.sort(data.toMutableList())
    sorter.setStrategy(QuickSort())
    sorter.sort(data.toMutableList())
    sorter.setStrategy(MergeSort())
    sorter.sort(data.toMutableList())

    println("\n════ Discount Strategies ═══════════════════════")
    val cart = ShoppingCart()
    cart.addItem("Kotlin Book",   49.99)
    cart.addItem("Mechanical Keyboard", 129.99)
    cart.addItem("USB Hub",       29.99)

    println("\n── No discount ──")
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