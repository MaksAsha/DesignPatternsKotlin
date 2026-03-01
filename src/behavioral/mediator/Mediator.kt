package behavioral.mediator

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

    // Runway state
    private data class Runway(val id: Int, var isOccupied: Boolean = false, var occupiedBy: String = "")
    private val runways = listOf(Runway(1), Runway(2), Runway(3))

    // Registered flights
    private val activeFlights = mutableListOf<Flight>()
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

        // Notify next aircraft in holding pattern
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

    // Register all flights with the mediator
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