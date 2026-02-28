package creational.prototype

// ─── Prototype Interface ───────────────────────────────────
interface Prototype<T> {
    fun clone(): T
}

// ─── Product: Skills and Equipment ────────────────────────
data class Skill(
    val name: String,
    val damage: Int,
    val cooldown: Int
)

data class Equipment(
    val weapon: String,
    val armor: String,
    val accessory: String?
)

// ─── Concrete Prototype ────────────────────────────────────
data class GameCharacter(
    val id: String,
    var name: String,
    var characterClass: String,
    var level: Int,
    var health: Int,
    var mana: Int,
    var skills: MutableList<Skill>,      // deep copy required
    var equipment: Equipment,            // deep copy required
    var attributes: MutableMap<String, Int>
) : Prototype<GameCharacter> {

    // Shallow copy would share references — deep copy creates independent object
    override fun clone(): GameCharacter = copy(
        id         = java.util.UUID.randomUUID().toString(),
        skills     = skills.toMutableList(),          // new list, same Skill objects (immutable — safe)
        attributes = attributes.toMutableMap()        // new map with copied entries
        // equipment is a data class — copy() gives a new instance automatically
    )

    override fun toString(): String = """
        ┌─── Character ────────────────────────────┐
        │ ID:        $id
        │ Name:      $name  ($characterClass)
        │ Level:     $level
        │ HP / MP:   $health / $mana
        │ Weapon:    ${equipment.weapon}
        │ Armor:     ${equipment.armor}
        │ Skills:    ${skills.joinToString { it.name }}
        │ STR / AGI: ${attributes["strength"]} / ${attributes["agility"]}
        └──────────────────────────────────────────┘
    """.trimIndent()
}

// ─── Prototype Registry ────────────────────────────────────
// Stores pre-configured prototypes and hands out clones on demand
class CharacterRegistry {

    private val templates = mutableMapOf<String, GameCharacter>()

    fun register(key: String, character: GameCharacter) {
        templates[key] = character
    }

    fun create(key: String): GameCharacter {
        val template = templates[key]
            ?: throw IllegalArgumentException("No template found for key: '$key'")
        return template.clone()
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    // ── Define base templates ──────────────────────────────
    val warriorTemplate = GameCharacter(
        id              = "template-warrior",
        name            = "Warrior",
        characterClass  = "Warrior",
        level           = 1,
        health          = 200,
        mana            = 50,
        skills          = mutableListOf(
            Skill("Slash", damage = 35, cooldown = 1),
            Skill("Shield Block", damage = 0, cooldown = 3)
        ),
        equipment       = Equipment(weapon = "Iron Sword", armor = "Chain Mail", accessory = null),
        attributes      = mutableMapOf("strength" to 18, "agility" to 8)
    )

    val mageTemplate = GameCharacter(
        id              = "template-mage",
        name            = "Mage",
        characterClass  = "Mage",
        level           = 1,
        health          = 80,
        mana            = 200,
        skills          = mutableListOf(
            Skill("Fireball", damage = 75, cooldown = 2),
            Skill("Frost Nova", damage = 40, cooldown = 4)
        ),
        equipment       = Equipment(weapon = "Oak Staff", armor = "Cloth Robe", accessory = "Mana Crystal"),
        attributes      = mutableMapOf("strength" to 5, "agility" to 10)
    )

    // ── Register templates in the registry ─────────────────
    val registry = CharacterRegistry()
    registry.register("warrior", warriorTemplate)
    registry.register("mage", mageTemplate)

    // ── Clone and customize — no constructor calls needed ──
    val player1 = registry.create("warrior").apply {
        name   = "Ragnar"
        level  = 15
        health = 450
        attributes["strength"] = 32
        skills.add(Skill("Whirlwind", damage = 60, cooldown = 5))
    }

    val player2 = registry.create("warrior").apply {
        name      = "Bjorn"
        level     = 12
        equipment = equipment.copy(weapon = "Battle Axe", armor = "Plate Armor")
        attributes["agility"] = 14
    }

    val player3 = registry.create("mage").apply {
        name = "Elara"
        level = 20
        mana  = 400
        skills.add(Skill("Meteor", damage = 150, cooldown = 8))
    }

    // ── Verify independence — modifying clone doesn't affect template ──
    println("=== Templates are unchanged ===")
    println("Warrior template skills: ${warriorTemplate.skills.map { it.name }}")
    println("Player1 skills:          ${player1.skills.map { it.name }}")

    println("\n=== Created Characters ===")
    println(player1)
    println(player2)
    println(player3)
}