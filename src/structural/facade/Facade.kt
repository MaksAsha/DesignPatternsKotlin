package structural.facade

// ─── Complex Subsystem Classes ─────────────────────────────
// Each class has its own API — low-level and detailed

class Projector {
    var isOn = false
    var inputSource = ""

    fun turnOn() {
        isOn = true
        println("  [Projector] Powered on")
    }

    fun turnOff() {
        isOn = false
        println("  [Projector] Powered off")
    }

    fun setInput(source: String) {
        inputSource = source
        println("  [Projector] Input set to $source")
    }

    fun setResolution(resolution: String) =
        println("  [Projector] Resolution set to $resolution")
}

class SoundSystem {
    var volumeLevel = 0
    var isOn = false
    var mode = ""

    fun turnOn() {
        isOn = true
        println("  [Sound] Powered on")
    }

    fun turnOff() {
        isOn = false
        println("  [Sound] Powered off")
    }

    fun setVolume(level: Int) {
        volumeLevel = level
        println("  [Sound] Volume set to $level")
    }

    fun setSurroundMode(mode: String) {
        this.mode = mode
        println("  [Sound] Surround mode: $mode")
    }

    fun mute() = println("  [Sound] Muted")
}

class StreamingPlayer {
    var isOn = false
    var currentContent = ""

    fun turnOn() {
        isOn = true
        println("  [Player] Powered on")
    }

    fun turnOff() {
        isOn = false
        println("  [Player] Powered off")
    }

    fun login(account: String) =
        println("  [Player] Logged in as $account")

    fun play(content: String) {
        currentContent = content
        println("  [Player] Playing: \"$content\"")
    }

    fun pause() = println("  [Player] Paused")
    fun stop()  = println("  [Player] Stopped")
}

class SmartLighting {
    var brightness = 100

    fun dim(percent: Int) {
        brightness = percent
        println("  [Lights] Dimmed to $percent%")
    }

    fun turnOff()  = println("  [Lights] Turned off")
    fun turnOn()   = println("  [Lights] Turned on")
    fun setScene(scene: String) = println("  [Lights] Scene set to '$scene'")
}

class AirConditioner {
    var temperatureLevel = 22

    fun setTemperature(temp: Int) {
        temperatureLevel = temp
        println("  [AC] Temperature set to ${temp}°C")
    }

    fun turnOn()  = println("  [AC] Turned on")
    fun turnOff() = println("  [AC] Turned off")
}

class SecuritySystem {
    fun disarm() = println("  [Security] System disarmed")
    fun arm()    = println("  [Security] System armed")
    fun setMode(mode: String) = println("  [Security] Mode set to '$mode'")
}

// ─── Facade ────────────────────────────────────────────────
// Hides all subsystem complexity behind simple, intent-based methods
class HomeTheaterFacade(
    private val projector:  Projector,
    private val sound:      SoundSystem,
    private val player:     StreamingPlayer,
    private val lights:     SmartLighting,
    private val ac:         AirConditioner,
    private val security:   SecuritySystem
) {
    // One method replaces ~10 low-level calls
    fun watchMovie(title: String, account: String = "user@example.com") {
        println("\n🎬 Preparing to watch \"$title\"...")
        security.disarm()
        lights.setScene("cinema")
        lights.dim(10)
        ac.turnOn()
        ac.setTemperature(21)
        projector.turnOn()
        projector.setInput("HDMI-1")
        projector.setResolution("4K")
        sound.turnOn()
        sound.setSurroundMode("Dolby Atmos")
        sound.setVolume(40)
        player.turnOn()
        player.login(account)
        player.play(title)
        println("✅ Enjoy your movie!\n")
    }

    fun pauseMovie() {
        println("\n⏸️  Pausing movie...")
        player.pause()
        lights.dim(40)
        sound.setVolume(10)
        println("✅ Movie paused\n")
    }

    fun resumeMovie() {
        println("\n▶️  Resuming movie...")
        player.play("(resuming)")
        lights.dim(10)
        sound.setVolume(40)
        println("✅ Movie resumed\n")
    }

    fun endMovie() {
        println("\n⏹️  Shutting down home theater...")
        player.stop()
        player.turnOff()
        sound.mute()
        sound.turnOff()
        projector.turnOff()
        lights.turnOn()
        lights.dim(100)
        ac.turnOff()
        security.arm()
        println("✅ Home theater off. Goodnight!\n")
    }

    fun gamingMode() {
        println("\n🎮 Switching to gaming mode...")
        security.disarm()
        lights.setScene("gaming")
        lights.dim(30)
        projector.turnOn()
        projector.setInput("HDMI-2")
        projector.setResolution("1080p 120Hz")
        sound.turnOn()
        sound.setSurroundMode("Stereo")
        sound.setVolume(50)
        ac.turnOn()
        ac.setTemperature(20)
        println("✅ Gaming mode ready!\n")
    }
}

// ─── Client ────────────────────────────────────────────────
// Client only interacts with the Facade — knows nothing about subsystems
fun main() {

    val theater = HomeTheaterFacade(
        projector = Projector(),
        sound     = SoundSystem(),
        player    = StreamingPlayer(),
        lights    = SmartLighting(),
        ac        = AirConditioner(),
        security  = SecuritySystem()
    )

    // Simple, intent-based API
    theater.watchMovie("Interstellar")
    theater.pauseMovie()
    theater.resumeMovie()
    theater.endMovie()
    theater.gamingMode()
}