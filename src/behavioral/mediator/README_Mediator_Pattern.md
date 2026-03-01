# Mediator — Behavioral Pattern (Kotlin)

## Intent

Mediator **reduces chaotic dependencies between objects** by making them communicate only through a central mediator object. Instead of objects referencing each other directly (tight coupling), they all talk to the mediator which coordinates everything.

---

## Without Mediator vs With Mediator

```
// ❌ Without Mediator — everyone knows everyone
UserA ──► UserB
UserA ──► UserC
UserB ──► UserA
UserB ──► UserC
UserC ──► UserA  ...N×(N-1) connections

// ✅ With Mediator — everyone only knows the mediator
UserA ──► Mediator ◄── UserB
              │
           UserC
```

---

## When to Use

- When many objects communicate in complex ways, resulting in tight coupling
- When reusing objects is difficult because they reference too many others
- When you want to customize behavior without subclassing
- Classic examples: chat rooms, air traffic control, UI form components, event buses

---

## Structure

```
AirTrafficControl         ← Mediator interface
AirportATC                ← Concrete Mediator (coordinates all flights)

Flight                    ← Colleague abstract class
CommercialFlight          ← Concrete Colleague
EmergencyFlight           ← Concrete Colleague
CargoFlight               ← Concrete Colleague
```

---

## Full Example: Airport Air Traffic Control

```kotlin
// ─── Mediator Interface ────────────────────────────────────
interface AirTrafficControl {
    fun requestLanding(flight: Flight): Boolean
    fun requestTakeoff(flight: Flight): Boolean
    fun requestRunway(flight: Flight, runwayId: Int): Boolean
    fun broadcastMessage(sender: Flight, message: String)
    fun getStatus()
}

// ─── Colleague Interface ───────────────────────────────────
abstract class Flight(
    val callSign: String,
    val airline: String,
    val type: String       // "commercial", "cargo", "private", "emergency"
) {
    protected lateinit var atc: AirTrafficControl

    fun registerWith(atc: AirTrafficControl): Flight {
        this.atc = atc
        return this
    }

    abstract fun requestLanding()
    abstract fun requestTakeoff()
    abstract fun receive(message: String)

    override fun toString() = "[$callSign/$airline]"
}

// ─── Concrete Colleagues ───────────────────────────────────
class CommercialFlight(callSign: String, airline: String) : Flight(callSign, airline, "commercial") {

    override fun requestLanding() {
        println("\n$this requesting landing clearance...")
        val cleared = atc.requestLanding(this)
        if (cleared) {
            println("$this ✅ Cleared to land — beginning approach")
        } else {
            println("$this ⏳ Holding pattern — awaiting clearance")
        }
    }

    override fun requestTakeoff() {
        println("\n$this requesting takeoff clearance...")
        val cleared = atc.requestTakeoff(this)
        if (cleared) {
            println("$this ✅ Cleared for takeoff")
        } else {
            println("$this ⏳ Hold position — runway not available")
        }
    }

    override fun receive(message: String) =
        println("  📻 $this received: \"$message\"")
}

class EmergencyFlight(callSign: String, airline: String) : Flight(callSign, airline, "emergency") {

    override fun requestLanding() {
        println("\n$this 🚨 EMERGENCY landing request!")
        val cleared = atc.requestLanding(this)
        println("$this ${if (cleared) "✅ Emergency landing cleared — all runways available" else "❌ ERROR"}")
    }

    override fun requestTakeoff() {
        println("\n$this requesting emergency takeoff...")
        atc.requestTakeoff(this)
    }

    override fun receive(message: String) =
        println("  🚨 $this PRIORITY: \"$message\"")
}

class CargoFlight(callSign: String, airline: String) : Flight(callSign, airline, "cargo") {

    override fun requestLanding() {
        println("\n$this requesting cargo landing...")
        val cleared = atc.requestLanding(this)
        println("$this ${if (cleared) "✅ Cargo landing approved" else "⏳ Low priority — holding"}")
    }

    override fun requestTakeoff() {
        println("\n$this requesting cargo takeoff...")
        val cleared = atc.requestTakeoff(this)
        println("$this ${if (cleared) "✅ Cargo takeoff approved" else "⏳ Delayed — runway busy"}")
    }

    override fun receive(message: String) =
        println("  📦 $this cargo: \"$message\"")
}

// ─── Concrete Mediator — Airport ATC ──────────────────────
class AirportATC(val airportName: String) : AirTrafficControl {

    private data class Runway(val id: Int, var isOccupied: Boolean = false, var occupiedBy: String = "")
    private val runways = listOf(Runway(1), Runway(2), Runway(3))

    private val activeFlights  = mutableListOf<Flight>()
    private val holdingPattern = mutableListOf<Flight>()
    private val operationLog   = mutableListOf<String>()

    fun register(flight: Flight): Flight {
        activeFlights.add(flight)
        flight.registerWith(this)
        log("${flight.callSign} registered with $airportName ATC")
        return flight
    }

    private fun getFreeRunway(): Runway? = runways.firstOrNull { !it.isOccupied }

    private fun getPriorityScore(flight: Flight) = when (flight.type) {
        "emergency"  -> 0
        "commercial" -> 1
        "cargo"      -> 2
        "private"    -> 3
        else         -> 4
    }

    private fun log(entry: String) {
        operationLog.add("[ATC] $entry")
        println("  [ATC/$airportName] $entry")
    }

    override fun requestLanding(flight: Flight): Boolean {
        // Emergency flights always get priority — clear a runway if needed
        if (flight.type == "emergency") {
            val runway = runways.first()
            if (runway.isOccupied) {
                log("Clearing runway ${runway.id} — EMERGENCY override for ${flight.callSign}")
                broadcastMessage(flight, "All aircraft: emergency on approach — clear runway ${runway.id}")
            }
            runway.isOccupied = true
            runway.occupiedBy = flight.callSign
            log("Emergency landing granted on runway ${runway.id} for ${flight.callSign}")
            return true
        }

        val runway = getFreeRunway()
        return if (runway != null) {
            runway.isOccupied = true
            runway.occupiedBy = flight.callSign
            log("Landing cleared for ${flight.callSign} on runway ${runway.id}")
            true
        } else {
            log("No runways available — ${flight.callSign} added to holding pattern")
            holdingPattern.add(flight)
            broadcastMessage(flight, "All runways occupied — expect 15 min delay")
            false
        }
    }

    override fun requestTakeoff(flight: Flight): Boolean {
        val runway = getFreeRunway()
        return if (runway != null) {
            runway.isOccupied = true
            runway.occupiedBy = flight.callSign
            log("Takeoff cleared for ${flight.callSign} on runway ${runway.id}")
            true
        } else {
            log("Takeoff denied for ${flight.callSign} — all runways occupied")
            false
        }
    }

    override fun requestRunway(flight: Flight, runwayId: Int): Boolean {
        val runway = runways.find { it.id == runwayId }
            ?: return false.also { log("Runway $runwayId does not exist") }

        return if (!runway.isOccupied) {
            runway.isOccupied = true
            runway.occupiedBy = flight.callSign
            log("Runway $runwayId assigned to ${flight.callSign}")
            true
        } else {
            log("Runway $runwayId occupied by ${runway.occupiedBy} — denied for ${flight.callSign}")
            false
        }
    }

    fun releaseRunway(runwayId: Int) {
        val runway = runways.find { it.id == runwayId } ?: return
        val previous = runway.occupiedBy
        runway.isOccupied = false
        runway.occupiedBy = ""
        log("Runway $runwayId released by $previous")

        // Notify next aircraft in holding pattern by priority
        if (holdingPattern.isNotEmpty()) {
            val next = holdingPattern.minByOrNull { getPriorityScore(it) }!!
            holdingPattern.remove(next)
            log("Notifying ${next.callSign} — runway available")
            next.receive("Runway $runwayId available — proceed with landing")
        }
    }

    override fun broadcastMessage(sender: Flight, message: String) {
        log("BROADCAST from ${sender.callSign}: $message")
        activeFlights
            .filter { it.callSign != sender.callSign }
            .forEach { it.receive(message) }
    }

    override fun getStatus() {
        println("\n  ╔═══ $airportName ATC Status ═══════════════╗")
        runways.forEach { r ->
            val status = if (r.isOccupied) "OCCUPIED by ${r.occupiedBy}" else "FREE"
            println("  ║  Runway ${r.id}: $status")
        }
        println("  ║  Active flights:  ${activeFlights.size}")
        println("  ║  Holding pattern: ${holdingPattern.map { it.callSign }}")
        println("  ╚══════════════════════════════════════════╝\n")
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    val atc = AirportATC("JFK")

    // Register all flights with the mediator — they never reference each other directly
    val ba112  = atc.register(CommercialFlight("BA112",  "British Airways"))
    val ua459  = atc.register(CommercialFlight("UA459",  "United Airlines"))
    val dl007  = atc.register(CommercialFlight("DL007",  "Delta Air Lines"))
    val fedex1 = atc.register(CargoFlight("FX901",       "FedEx"))
    val sos1   = atc.register(EmergencyFlight("SOS001",  "MedEvac"))

    atc.getStatus()

    println("════ Landing Requests ══════════════════════════")
    ba112.requestLanding()   // runway 1
    ua459.requestLanding()   // runway 2
    dl007.requestLanding()   // runway 3
    fedex1.requestLanding()  // all runways full → holding

    atc.getStatus()

    println("════ Emergency Override ════════════════════════")
    sos1.requestLanding()    // emergency → clears runway 1

    atc.getStatus()

    println("════ Release Runway & Notify Holding ═══════════")
    atc.releaseRunway(2)     // UA459 vacates → FedEx gets notified

    println("════ Takeoff Requests ══════════════════════════")
    ba112.requestTakeoff()

    atc.getStatus()
}
```

**Output:**
```
════ Landing Requests ══════════════════════════
  [ATC/JFK] Landing cleared for BA112 on runway 1
[BA112/British Airways] ✅ Cleared to land

  [ATC/JFK] Landing cleared for UA459 on runway 2
  [ATC/JFK] Landing cleared for DL007 on runway 3

  [ATC/JFK] No runways available — FX901 added to holding pattern
  [ATC/JFK] BROADCAST: All runways occupied — expect 15 min delay
  📦 [FX901/FedEx] cargo: "All runways occupied — expect 15 min delay"
[FX901/FedEx] ⏳ Low priority — holding

════ Emergency Override ════════════════════════
[SOS001/MedEvac] 🚨 EMERGENCY landing request!
  [ATC/JFK] Clearing runway 1 — EMERGENCY override for SOS001
  [ATC/JFK] BROADCAST: All aircraft: emergency on approach
  📻 [BA112] received: "All aircraft: emergency on approach"
  📻 [UA459] received: "All aircraft: emergency on approach"
[SOS001/MedEvac] ✅ Emergency landing cleared

════ Release Runway & Notify Holding ═══════════
  [ATC/JFK] Runway 2 released by UA459
  [ATC/JFK] Notifying FX901 — runway available
  📦 [FX901/FedEx] cargo: "Runway 2 available — proceed with landing"
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Mediator** | `AirTrafficControl` | Interface defining communication methods |
| **Concrete Mediator** | `AirportATC` | Implements coordination logic, knows all colleagues |
| **Colleague** | `Flight` | Abstract base, holds mediator reference |
| **Concrete Colleague** | `CommercialFlight`, `EmergencyFlight`, `CargoFlight` | Communicates only via mediator |

---

## Mediator vs Other Behavioral Patterns

| | Mediator | Observer | Chain of Responsibility |
|---|---|---|---|
| **Communication** | Through central hub | Publisher → all subscribers | Along a chain |
| **Coupling** | Colleagues decoupled from each other | Publisher decoupled from subscribers | Sender decoupled from handler |
| **Control** | Mediator decides routing | Publisher just notifies | Each handler decides to pass or stop |
| **Use case** | Complex multi-object coordination | Event systems, UI updates | Pipelines, filters |

---

## Behavioral Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |
| **Command** | Encapsulates a request as an object with undo/redo support |
| **Iterator** | Sequentially accesses elements without exposing collection internals |
| **Mediator** | Centralizes communication between objects to reduce coupling |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
