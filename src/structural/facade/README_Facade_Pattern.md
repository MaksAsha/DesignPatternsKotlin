# Facade — Structural Pattern (Kotlin)

## Intent

Facade provides a **simplified interface** to a complex subsystem. It doesn't add new functionality — it hides complexity behind a clean, easy-to-use API so the client doesn't need to know about all the moving parts underneath.

---

## When to Use

- When you want to provide a simple interface to a complex subsystem
- When there are many dependencies between clients and implementation classes
- When you want to layer your subsystems — each layer has a Facade as its entry point
- Classic examples: frameworks, SDKs, OS APIs, database connection helpers

---

## Structure

```
HomeTheaterFacade         ← Facade (simple intent-based API)
    ├── watchMovie()
    ├── pauseMovie()
    ├── resumeMovie()
    ├── endMovie()
    └── gamingMode()

Projector                 ← Subsystem class
SoundSystem               ← Subsystem class
StreamingPlayer           ← Subsystem class
SmartLighting             ← Subsystem class
AirConditioner            ← Subsystem class
SecuritySystem            ← Subsystem class
```

---

## Kotlin Pitfall: JVM Signature Clash

When a `var` property and a method share the same name, Kotlin generates conflicting JVM signatures:

```kotlin
// ❌ WRONG — Kotlin generates setVolume() for the property setter
//           which clashes with your custom setVolume() method
class SoundSystem {
    var volume = 0              // generates getVolume() + setVolume()
    fun setVolume(level: Int)   // ← clashes with generated setVolume()!
}

// ✅ CORRECT — rename the backing field
class SoundSystem {
    var volumeLevel = 0         // generates getVolumeLevel() + setVolumeLevel()
    fun setVolume(level: Int) { // ← no clash
        volumeLevel = level
    }
}
```

**Rule:** if you have `var xyzName`, never name a method `setXyzName()`. Either rename the field or rename the method.

---

## Full Example: Home Theater System

```kotlin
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
    var volumeLevel = 0          // renamed to avoid JVM clash with setVolume()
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
    var temperature = 22

    fun setTemperature(temp: Int) {
        temperature = temp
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
    private val projector : Projector,
    private val sound     : SoundSystem,
    private val player    : StreamingPlayer,
    private val lights    : SmartLighting,
    private val ac        : AirConditioner,
    private val security  : SecuritySystem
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

    theater.watchMovie("Interstellar")
    theater.pauseMovie()
    theater.resumeMovie()
    theater.endMovie()
    theater.gamingMode()
}
```

**Output:**
```
🎬 Preparing to watch "Interstellar"...
  [Security] System disarmed
  [Lights] Scene set to 'cinema'
  [Lights] Dimmed to 10%
  [AC] Turned on
  [AC] Temperature set to 21°C
  [Projector] Powered on
  [Projector] Input set to HDMI-1
  [Projector] Resolution set to 4K
  [Sound] Powered on
  [Sound] Surround mode: Dolby Atmos
  [Sound] Volume set to 40
  [Player] Powered on
  [Player] Logged in as user@example.com
  [Player] Playing: "Interstellar"
✅ Enjoy your movie!

⏸️  Pausing movie...
  [Player] Paused
  [Lights] Dimmed to 40%
  [Sound] Volume set to 10
✅ Movie paused
...
```

---

## The Key Insight

```kotlin
// ❌ Without Facade — client must coordinate all subsystems manually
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

// ✅ With Facade — one meaningful call
theater.watchMovie("Interstellar")
```

The subsystem classes still exist and can be used directly if needed. Facade just provides a shortcut for common workflows.

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Facade** | `HomeTheaterFacade` | Simple intent-based API, orchestrates subsystems |
| **Subsystem** | `Projector`, `SoundSystem`, ... | Complex low-level classes, unaware of the Facade |
| **Client** | `main()` | Only talks to the Facade |

---

## Facade vs Other Structural Patterns

| | Facade | Adapter | Decorator |
|---|---|---|---|
| **Intent** | Simplify a complex subsystem | Fix incompatible interfaces | Add behavior to an object |
| **Interface** | New simpler interface | Converts to expected interface | Same interface as wrapped |
| **Wraps** | Many classes | One class | One object |
| **Hides complexity** | ✅ Yes | ❌ No | ❌ No |

---

## Structural Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Adapter** | Makes incompatible interfaces work together |
| **Bridge** | Decouples abstraction from implementation for independent variation |
| **Composite** | Composes objects into trees, treats individual and group uniformly |
| **Decorator** | Adds behavior dynamically by wrapping objects in stacked decorators |
| **Facade** | Provides a simple interface to a complex subsystem |

---

*Part of the **Structural Patterns** series — Kotlin Edition*
