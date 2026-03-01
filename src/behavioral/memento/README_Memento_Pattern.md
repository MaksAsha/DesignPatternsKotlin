# Memento — Behavioral Pattern (Kotlin)

## Intent

Memento lets you **save and restore the previous state** of an object without revealing the details of its implementation. The state is stored in a separate "memento" object that only the originator can read.

---

## Three Participants

```
Originator  — the object whose state we want to save/restore
Memento     — immutable snapshot of the originator's state (opaque to others)
Caretaker   — stores mementos, never inspects their contents
```

---

## When to Use

- When you need to implement **undo/redo** or save/restore functionality
- When direct access to an object's fields would break encapsulation
- When you want to take **snapshots** of an object's state at various points
- Classic examples: game saves, text editor undo, database transactions, version control

---

## Structure

```
GameMemento               ← Memento (immutable snapshot, opaque to caretaker)
GameState                 ← Internal state data class
GameCharacter             ← Originator (creates and restores mementos)
SaveManager               ← Caretaker (stores mementos, never reads them)
```

---

## The Key Rule: Encapsulation

```kotlin
// ✅ Only Originator creates mementos
val memento = character.save("slot1")   // GameCharacter.save()

// ✅ Only Originator reads memento contents
character.restore(memento)              // GameCharacter.restore()

// ❌ Caretaker NEVER inspects memento contents
val hp = memento.health                 // compile error — private!
```

The `private constructor` and `internal` modifier on `GameMemento` ensure only `GameCharacter` (in the same module) can create and read mementos.

---

## Full Example: Game Save System

```kotlin
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// ─── Memento ───────────────────────────────────────────────
// Immutable snapshot — only GameCharacter can read its contents
class GameMemento private constructor(
    val saveName: String,
    val timestamp: String,
    private val level: Int,
    private val health: Int,
    private val mana: Int,
    private val experience: Int,
    private val gold: Int,
    private val position: Pair<Int, Int>,
    private val inventory: List<String>,
    private val skills: List<String>,
    private val questsCompleted: List<String>
) {
    // Only GameCharacter (originator) can restore from this memento
    internal fun restore() = GameState(
        level, health, mana, experience, gold,
        position, inventory.toMutableList(),
        skills.toMutableList(), questsCompleted.toMutableList()
    )

    fun describe() = buildString {
        appendLine("  💾 Save: \"$saveName\" [$timestamp]")
        appendLine("     Level=$level HP=$health MP=$mana Gold=$gold")
        appendLine("     Position=$position XP=$experience")
        appendLine("     Inventory: ${inventory.joinToString()}")
        append(    "     Quests: ${questsCompleted.joinToString()}")
    }

    companion object {
        // Factory — only GameCharacter calls this
        internal fun create(saveName: String, state: GameState) = GameMemento(
            saveName        = saveName,
            timestamp       = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
            level           = state.level,
            health          = state.health,
            mana            = state.mana,
            experience      = state.experience,
            gold            = state.gold,
            position        = state.position,
            inventory       = state.inventory.toList(),        // deep copy
            skills          = state.skills.toList(),           // deep copy
            questsCompleted = state.questsCompleted.toList()   // deep copy
        )
    }
}

// ─── Internal State ────────────────────────────────────────
data class GameState(
    var level: Int,
    var health: Int,
    var mana: Int,
    var experience: Int,
    var gold: Int,
    var position: Pair<Int, Int>,
    val inventory: MutableList<String>,
    val skills: MutableList<String>,
    val questsCompleted: MutableList<String>
)

// ─── Originator ────────────────────────────────────────────
class GameCharacter(name: String) {

    val name: String = name
    private var state = GameState(
        level = 1, health = 100, mana = 50, experience = 0, gold = 0,
        position = Pair(0, 0),
        inventory = mutableListOf("Rusty Sword", "Health Potion"),
        skills = mutableListOf("Basic Attack"),
        questsCompleted = mutableListOf()
    )

    fun gainExperience(xp: Int) {
        state.experience += xp
        if (state.experience >= state.level * 100) {
            state.level++
            state.health = 100 + state.level * 20
            state.mana   = 50  + state.level * 10
            println("  ⬆️  LEVEL UP! Now level ${state.level}")
        }
        println("  ✨ Gained $xp XP (total: ${state.experience})")
    }

    fun takeDamage(damage: Int) {
        state.health = maxOf(0, state.health - damage)
        println("  💔 Took $damage damage (HP: ${state.health})")
    }

    fun collectItem(item: String) {
        state.inventory.add(item)
        println("  🎒 Collected: $item")
    }

    fun earnGold(amount: Int) {
        state.gold += amount
        println("  💰 Earned $amount gold (total: ${state.gold})")
    }

    fun moveTo(x: Int, y: Int) {
        state.position = Pair(x, y)
        println("  🗺️  Moved to ($x, $y)")
    }

    fun learnSkill(skill: String) {
        state.skills.add(skill)
        println("  📚 Learned skill: $skill")
    }

    fun completeQuest(quest: String) {
        state.questsCompleted.add(quest)
        println("  ✅ Quest completed: $quest")
    }

    // ── Memento operations ─────────────────────────────────
    fun save(saveName: String): GameMemento {
        val memento = GameMemento.create(saveName, state)
        println("  💾 Game saved: \"$saveName\"")
        return memento
    }

    fun restore(memento: GameMemento) {
        state = memento.restore()
        println("  🔄 Restored from: \"${memento.saveName}\"")
    }

    fun printStatus() {
        println("""
            ┌─── $name ──────────────────────────────────┐
            │ Level: ${state.level}   HP: ${state.health}   MP: ${state.mana}
            │ XP: ${state.experience}   Gold: ${state.gold}
            │ Position: ${state.position}
            │ Inventory: ${state.inventory.joinToString()}
            │ Skills: ${state.skills.joinToString()}
            │ Quests: ${state.questsCompleted.joinToString().ifEmpty { "none" }}
            └────────────────────────────────────────────┘
        """.trimIndent())
    }
}

// ─── Caretaker ─────────────────────────────────────────────
// Manages save slots — never inspects memento contents
class SaveManager {

    private val saveSlots   = mutableMapOf<String, GameMemento>()
    private val saveHistory = mutableListOf<GameMemento>()

    fun save(character: GameCharacter, slotName: String): GameMemento {
        val memento = character.save(slotName)
        saveSlots[slotName] = memento
        saveHistory.add(memento)
        return memento
    }

    fun load(character: GameCharacter, slotName: String) {
        val memento = saveSlots[slotName]
            ?: throw IllegalArgumentException("Save slot '$slotName' not found")
        character.restore(memento)
    }

    fun quickSave(character: GameCharacter) = save(character, "QuickSave")
    fun quickLoad(character: GameCharacter) = load(character, "QuickSave")

    fun listSaves() {
        println("\n  ╔═══ Save Manager ══════════════════════════╗")
        if (saveSlots.isEmpty()) {
            println("  ║  No saves found")
        } else {
            saveSlots.values.forEach { println(it.describe()) }
        }
        println("  ╚══════════════════════════════════════════╝")
    }

    fun deleteSave(slotName: String) {
        saveSlots.remove(slotName)
        println("  🗑️  Deleted save: \"$slotName\"")
    }

    fun hasSave(slotName: String) = saveSlots.containsKey(slotName)
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    val hero  = GameCharacter("Aragorn")
    val saves = SaveManager()

    println("════ Starting Adventure ════════════════════════")
    hero.printStatus()

    println("\n════ Act 1: Village ════════════════════════════")
    hero.moveTo(10, 5)
    hero.collectItem("Iron Shield")
    hero.earnGold(50)
    hero.completeQuest("Help the Blacksmith")
    saves.save(hero, "Act1_Village")
    hero.printStatus()

    println("\n════ Act 2: Dark Forest ════════════════════════")
    hero.moveTo(45, 30)
    hero.gainExperience(150)
    hero.learnSkill("Fireball")
    hero.collectItem("Magic Staff")
    hero.earnGold(200)
    hero.completeQuest("Defeat the Forest Troll")
    saves.save(hero, "Act2_Forest")
    hero.printStatus()

    println("\n════ Boss Fight — Things go badly ══════════════")
    hero.moveTo(80, 60)
    hero.takeDamage(80)
    hero.takeDamage(45)
    println("  ☠️  Character is nearly dead!")

    println("\n════ Load Last Save ════════════════════════════")
    saves.load(hero, "Act2_Forest")
    hero.printStatus()

    println("\n════ Try Again — This Time We Win ══════════════")
    hero.gainExperience(300)
    hero.earnGold(500)
    hero.collectItem("Dragon Scale Armor")
    hero.completeQuest("Defeat the Dragon")
    saves.save(hero, "Act3_Victory")

    println("\n════ All Save Slots ════════════════════════════")
    saves.listSaves()

    println("\n════ Quick Save / Quick Load ════════════════════")
    saves.quickSave(hero)
    hero.takeDamage(999)
    hero.collectItem("Cursed Item")
    println("  Something went wrong!")
    saves.quickLoad(hero)
    println("  Restored from quick save:")
    hero.printStatus()
}
```

**Output:**
```
════ Act 1: Village ════════════════════════════
  🗺️  Moved to (10, 5)
  🎒 Collected: Iron Shield
  💰 Earned 50 gold (total: 50)
  ✅ Quest completed: Help the Blacksmith
  💾 Game saved: "Act1_Village"

════ Act 2: Dark Forest ════════════════════════
  🗺️  Moved to (45, 30)
  ✨ Gained 150 XP (total: 150)
  ⬆️  LEVEL UP! Now level 2
  📚 Learned skill: Fireball
  🎒 Collected: Magic Staff
  💰 Earned 200 gold (total: 250)
  ✅ Quest completed: Defeat the Forest Troll
  💾 Game saved: "Act2_Forest"

════ Boss Fight — Things go badly ══════════════
  💔 Took 80 damage (HP: 60)
  💔 Took 45 damage (HP: 15)
  ☠️  Character is nearly dead!

════ Load Last Save ════════════════════════════
  🔄 Restored from: "Act2_Forest"
┌─── Aragorn ──────────────────────────────────┐
│ Level: 2   HP: 140   MP: 70
│ XP: 150   Gold: 250
│ Position: (45, 30)
│ Inventory: Rusty Sword, Health Potion, Iron Shield, Magic Staff
│ Skills: Basic Attack, Fireball
│ Quests: Help the Blacksmith, Defeat the Forest Troll
└──────────────────────────────────────────────┘

════ All Save Slots ════════════════════════════
  💾 Save: "Act1_Village" [...]
  💾 Save: "Act2_Forest"  [...]
  💾 Save: "Act3_Victory" [...]
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Originator** | `GameCharacter` | Creates and restores mementos — only one who reads contents |
| **Memento** | `GameMemento` | Immutable snapshot, private internals, opaque to caretaker |
| **Caretaker** | `SaveManager` | Stores and retrieves mementos — never reads contents |

---

## Memento vs Command

| | Memento | Command |
|---|---|---|
| **Undo mechanism** | Restores full snapshot | Reverses specific operation |
| **State storage** | Complete state copy | Only what changed (delta) |
| **Memory usage** | Can be expensive | Lightweight |
| **Use case** | Game saves, checkpoints | Text editing, UI actions |

---

## Behavioral Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |
| **Command** | Encapsulates a request as an object with undo/redo support |
| **Iterator** | Sequentially accesses elements without exposing collection internals |
| **Mediator** | Centralizes communication between objects to reduce coupling |
| **Memento** | Saves and restores object state without breaking encapsulation |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
