package behavioral.memento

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
            saveName    = saveName,
            timestamp   = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
            level       = state.level,
            health      = state.health,
            mana        = state.mana,
            experience  = state.experience,
            gold        = state.gold,
            position    = state.position,
            inventory   = state.inventory.toList(),       // deep copy
            skills      = state.skills.toList(),          // deep copy
            questsCompleted = state.questsCompleted.toList()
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

    // ── State modifiers ────────────────────────────────────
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

    private val saveSlots = mutableMapOf<String, GameMemento>()
    private val saveHistory = mutableListOf<GameMemento>()  // ordered history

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

    fun hasSave(slotName: String) = saveSlots.containsKey(slotName)

    fun deleteSave(slotName: String) {
        saveSlots.remove(slotName)
        println("  🗑️  Deleted save: \"$slotName\"")
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    val hero    = GameCharacter("Aragorn")
    val saves   = SaveManager()

    println("════ Starting Adventure ════════════════════════")
    hero.printStatus()

    println("\n════ Act 1: Village ════════════════════════════")
    hero.moveTo(10, 5)
    hero.collectItem("Iron Shield")
    hero.earnGold(50)
    hero.completeQuest("Help the Blacksmith")

    // Save before entering dangerous area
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
    hero.printStatus()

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

    println("\n════ Load Very First Save ══════════════════════")
    saves.load(hero, "Act1_Village")
    hero.printStatus()

    println("\n════ Quick Save / Quick Load ════════════════════")
    saves.quickSave(hero)
    hero.takeDamage(999)
    hero.collectItem("Cursed Item")
    println("  Something went wrong!")
    hero.printStatus()

    saves.quickLoad(hero)
    println("  Restored from quick save:")
    hero.printStatus()
}