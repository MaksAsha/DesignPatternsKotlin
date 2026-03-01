// ─── Observer Interface ────────────────────────────────────
interface WeatherObserver {
    fun update(temperature: Double, humidity: Double, pressure: Double)
}

// ─── Subject ───────────────────────────────────────────────
class WeatherStation {
    private val observers = mutableListOf<WeatherObserver>()

    private var temperature = 0.0
    private var humidity    = 0.0
    private var pressure    = 0.0

    fun subscribe(observer: WeatherObserver)   = observers.add(observer)
    fun unsubscribe(observer: WeatherObserver) = observers.remove(observer)

    fun setMeasurements(temperature: Double, humidity: Double, pressure: Double) {
        this.temperature = temperature
        this.humidity    = humidity
        this.pressure    = pressure
        println("\n[Station] New data: ${temperature}°C, humidity=${humidity}%, pressure=${pressure}hPa")
        notifyObservers()
    }

    private fun notifyObservers() = observers.forEach {
        it.update(temperature, humidity, pressure)
    }
}

// ─── Concrete Observers ────────────────────────────────────
class PhoneDisplay(val owner: String) : WeatherObserver {
    override fun update(temperature: Double, humidity: Double, pressure: Double) {
        println("  📱 [$owner's phone] ${temperature}°C, humidity: ${humidity}%")
    }
}

class WindowDisplay : WeatherObserver {
    override fun update(temperature: Double, humidity: Double, pressure: Double) {
        println("  🪟 [Window] ${temperature}°C — ${if (temperature > 25) "Hot outside!" else "Comfortable"}")
    }
}

class WeatherLogger : WeatherObserver {
    private val log = mutableListOf<String>()

    override fun update(temperature: Double, humidity: Double, pressure: Double) {
        log.add("${temperature}°C / ${humidity}% / ${pressure}hPa")
        println("  📝 [Logger] Recorded (total: ${log.size} entries)")
    }

    fun printLog() = log.forEach { println("  $it") }
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val station = WeatherStation()

    val alice   = PhoneDisplay("Alice")
    val bob     = PhoneDisplay("Bob")
    val window  = WindowDisplay()
    val logger  = WeatherLogger()

    station.subscribe(alice)
    station.subscribe(bob)
    station.subscribe(window)
    station.subscribe(logger)

    station.setMeasurements(temperature = 22.5, humidity = 60.0, pressure = 1013.0)
    station.setMeasurements(temperature = 28.0, humidity = 75.0, pressure = 1008.0)

    println("\n── Bob unsubscribes ──")
    station.unsubscribe(bob)

    station.setMeasurements(temperature = 15.0, humidity = 80.0, pressure = 1020.0)

    println("\n── Log ──")
    logger.printLog()
}