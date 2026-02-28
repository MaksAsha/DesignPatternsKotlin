package creational.factory_method

// Лаконичный вариант через companion object
interface Machine {
    fun go(message: String)

    companion object {
        fun create(type: String, target: String): Machine = when (type) {
            "car" -> Car(target)
            "moto"   -> Moto(target)
            "plane"  -> Plane(target)
            else    -> throw IllegalArgumentException("Unknown type: $type")
        }
    }
}

class Car(private val model: String) : Machine {
    override fun go(message: String) {
        println(message)
    }
}

class Moto(private val model: String) : Machine {
    override fun go(message: String) {
        println(message)
    }
}

class Plane(private val model: String) : Machine {
    override fun go(message: String) {}
}

fun main(args: Array<String>) {
    // Using
    val n = Machine.create("car", "Lexus")
    n.go("Go")
}
