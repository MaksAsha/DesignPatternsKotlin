package behavioral.state

// ─── State Interface ───────────────────────────────────────
interface TrafficLightState {
    fun next(light: TrafficLight)
    fun display()
}

// ─── Context ───────────────────────────────────────────────
class TrafficLight {
    private var state: TrafficLightState = RedState()

    fun change() {
        state.display()
        state.next(this)
    }

    fun setState(state: TrafficLightState) {
        this.state = state
    }
}

// ─── Concrete States ───────────────────────────────────────
class RedState : TrafficLightState {
    override fun display() = println("🔴 RED    — Stop!")
    override fun next(light: TrafficLight) = light.setState(GreenState())
}

class GreenState : TrafficLightState {
    override fun display() = println("🟢 GREEN  — Go!")
    override fun next(light: TrafficLight) = light.setState(YellowState())
}

class YellowState : TrafficLightState {
    override fun display() = println("🟡 YELLOW — Slow down!")
    override fun next(light: TrafficLight) = light.setState(RedState())
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val light = TrafficLight()

    repeat(6) { light.change() }
}