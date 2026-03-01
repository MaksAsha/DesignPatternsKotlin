# Observer — Behavioral Pattern (Kotlin)

## Intent

Observer defines a **one-to-many dependency** between objects. When one object (publisher) changes state, all its dependents (subscribers) are **notified automatically**.

---

## When to Use

- When a change in one object requires updating others and you don't know how many
- When objects should notify other objects without knowing who they are
- Classic examples: UI data binding, event systems, notifications, live feeds

---

## Structure

```
WeatherObserver           ← Observer interface
PhoneDisplay              ← Concrete Observer
WindowDisplay             ← Concrete Observer
WeatherLogger             ← Concrete Observer

WeatherStation            ← Subject (maintains observer list, notifies on change)
```

---

## Full Example: Weather Station

```kotlin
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

    val alice  = PhoneDisplay("Alice")
    val bob    = PhoneDisplay("Bob")
    val window = WindowDisplay()
    val logger = WeatherLogger()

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
```

**Output:**
```
[Station] New data: 22.5°C, humidity=60.0%, pressure=1013.0hPa
  📱 [Alice's phone] 22.5°C, humidity: 60.0%
  📱 [Bob's phone] 22.5°C, humidity: 60.0%
  🪟 [Window] 22.5°C — Comfortable
  📝 [Logger] Recorded (total: 1 entries)

[Station] New data: 28.0°C, humidity=75.0%, pressure=1008.0hPa
  📱 [Alice's phone] 28.0°C, humidity: 75.0%
  📱 [Bob's phone] 28.0°C, humidity: 75.0%
  🪟 [Window] 28.0°C — Hot outside!
  📝 [Logger] Recorded (total: 2 entries)

── Bob unsubscribes ──

[Station] New data: 15.0°C, humidity=80.0%, pressure=1020.0hPa
  📱 [Alice's phone] 15.0°C, humidity: 80.0%
  🪟 [Window] 15.0°C — Comfortable
  📝 [Logger] Recorded (total: 3 entries)

── Log ──
  22.5°C / 60.0% / 1013.0hPa
  28.0°C / 75.0% / 1008.0hPa
  15.0°C / 80.0% / 1020.0hPa
```

---

## Kotlin Idiomatic Version

In real Kotlin projects Observer is often implemented via `StateFlow` or `SharedFlow`:

```kotlin
import kotlinx.coroutines.flow.*

data class Weather(val temperature: Double, val humidity: Double)

class WeatherStation {
    private val _weather = MutableStateFlow(Weather(0.0, 0.0))
    val weather: StateFlow<Weather> = _weather.asStateFlow()

    fun update(temperature: Double, humidity: Double) {
        _weather.value = Weather(temperature, humidity)
    }
}

// Subscription — works inside a coroutine scope
station.weather.collect { w ->
    println("${w.temperature}°C")
}
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Observer** | `WeatherObserver` | Interface with `update()` method |
| **Concrete Observer** | `PhoneDisplay`, `WindowDisplay`, `WeatherLogger` | Reacts to state changes |
| **Subject** | `WeatherStation` | Maintains observer list, calls `notifyObservers()` on change |

---

## Observer vs Other Behavioral Patterns

| | Observer | Mediator | Chain of Responsibility |
|---|---|---|---|
| **Communication** | Publisher → all subscribers | Through central hub | Along a chain |
| **Receivers** | All subscribers notified | Mediator decides routing | One handler processes |
| **Coupling** | Publisher unaware of subscribers | Colleagues unaware of each other | Sender unaware of handler |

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

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
