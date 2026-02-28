# Prototype — Creational Pattern (Kotlin)

## Intent

Prototype lets you **copy existing objects** without making your code dependent on their classes. Instead of creating a new object from scratch, you clone an existing one and modify only what's needed.

---

## When to Use

- When object creation is expensive (DB calls, heavy computation) and cloning is cheaper
- When you need many similar objects that differ only slightly
- When you want to avoid subclassing just to vary object configuration
- When the system should be independent of how objects are created and composed

---

## Structure

```
Prototype<T>          ← interface with clone()
GameCharacter         ← Concrete Prototype (implements deep clone)

CharacterRegistry     ← Prototype Registry
                         stores templates, returns clones on demand
```

---

## Full Example: Game Characters

```kotlin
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
        skills     = skills.toMutableList(),     // new list, same Skill objects (immutable — safe)
        attributes = attributes.toMutableMap()   // new map with copied entries
        // equipment is a data class with only String fields — safe to share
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
        id             = "template-warrior",
        name           = "Warrior",
        characterClass = "Warrior",
        level          = 1,
        health         = 200,
        mana           = 50,
        skills         = mutableListOf(
            Skill("Slash", damage = 35, cooldown = 1),
            Skill("Shield Block", damage = 0, cooldown = 3)
        ),
        equipment      = Equipment(weapon = "Iron Sword", armor = "Chain Mail", accessory = null),
        attributes     = mutableMapOf("strength" to 18, "agility" to 8)
    )

    val mageTemplate = GameCharacter(
        id             = "template-mage",
        name           = "Mage",
        characterClass = "Mage",
        level          = 1,
        health         = 80,
        mana           = 200,
        skills         = mutableListOf(
            Skill("Fireball", damage = 75, cooldown = 2),
            Skill("Frost Nova", damage = 40, cooldown = 4)
        ),
        equipment      = Equipment(weapon = "Oak Staff", armor = "Cloth Robe", accessory = "Mana Crystal"),
        attributes     = mutableMapOf("strength" to 5, "agility" to 10)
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
        name  = "Elara"
        level = 20
        mana  = 400
        skills.add(Skill("Meteor", damage = 150, cooldown = 8))
    }

    // ── Verify independence ────────────────────────────────
    println("=== Templates are unchanged ===")
    println("Warrior template skills: ${warriorTemplate.skills.map { it.name }}")
    println("Player1 skills:          ${player1.skills.map { it.name }}")

    println("\n=== Created Characters ===")
    println(player1)
    println(player2)
    println(player3)
}
```

**Output:**
```
=== Templates are unchanged ===
Warrior template skills: [Slash, Shield Block]
Player1 skills:          [Slash, Shield Block, Whirlwind]

=== Created Characters ===
┌─── Character ────────────────────────────┐
│ ID:        a3f1c2d4-...
│ Name:      Ragnar  (Warrior)
│ Level:     15
│ HP / MP:   450 / 50
│ Weapon:    Iron Sword
│ Armor:     Chain Mail
│ Skills:    Slash, Shield Block, Whirlwind
│ STR / AGI: 32 / 8
└──────────────────────────────────────────┘
...
```

---

## How `copy()` Works in Kotlin

`copy()` is a method **automatically generated by the compiler** for every `data class`. It creates a new object of the same type, copying all fields — but letting you override any of them.

```kotlin
data class GameCharacter(
    val id: String,
    var name: String,
    var level: Int,
    var skills: MutableList<Skill>
)

val original = GameCharacter("1", "Ragnar", 15, mutableListOf(Skill("Slash", 35, 1)))

// copy() with no arguments — exact copy of all fields
val clone = original.copy()

// copy() with arguments — only specified fields are replaced
val clone2 = original.copy(id = "2", level = 1)
```

Under the hood, the compiler generates roughly:

```kotlin
fun copy(
    id: String                  = this.id,
    name: String                = this.name,
    level: Int                  = this.level,
    skills: MutableList<Skill>  = this.skills  // ← same reference by default!
): GameCharacter = GameCharacter(id, name, level, skills)
```

Everything you **don't pass** is taken from `this`. Everything you pass — is replaced.

---

### The Problem: Shallow Copy by Default

For primitives and immutable objects this is perfectly safe. But for mutable collections it's a trap:

```kotlin
val original = GameCharacter(skills = mutableListOf(Skill("Slash", 35, 1)))

val clone = original.copy() // skills — same reference to the same list

clone.skills.add(Skill("Fireball", 75, 2))

println(original.skills) // [Slash, Fireball] ← original is polluted!
```

Both objects point to **the same list in memory**:

```
// ❌ Shallow copy — copy() with no arguments

original  ──► GameCharacter
                  skills ──────────────► [Slash, Shield Block]
clone     ──► GameCharacter                      ▲
                  skills ───────────────────────┘   (same reference!)
```

---

### The Solution: Pass New Copies Explicitly

This is exactly what our `clone()` does:

```kotlin
override fun clone(): GameCharacter = copy(
    // 1. Generate a new unique id
    id = java.util.UUID.randomUUID().toString(),

    // 2. Create a new list with the same elements
    //    Skill is an immutable data class — elements don't need to be copied
    skills = skills.toMutableList(),

    // 3. Create a new map with the same key-value pairs
    //    Int is a primitive — copied by value automatically
    attributes = attributes.toMutableMap()

    // 4. equipment is NOT passed — copy() will use this.equipment
    //    Safe because Equipment contains only String and String?
    //    which are immutable — they cannot be mutated through the reference
)
```

After the deep copy, each object has its own independent collections:

```
// ✅ Deep copy — our clone()

original  ──► GameCharacter
                  skills ──► [Slash, Shield Block]

clone     ──► GameCharacter
                  skills ──► [Slash, Shield Block]   (new independent list)
```

---

### When Is `copy()` Safe Without Extra Work?

| Field type | `copy()` alone | Needs explicit copy? |
|---|---|---|
| `Int`, `Boolean`, `Double` | ✅ Safe | No |
| `String` | ✅ Safe (immutable) | No |
| `data class` with only immutable fields | ✅ Safe | No |
| `MutableList`, `MutableSet` | ❌ Shared reference | **Yes** — `toMutableList()` |
| `MutableMap` | ❌ Shared reference | **Yes** — `toMutableMap()` |
| `data class` with mutable fields | ❌ Shared reference | **Yes** — recursive `clone()` |

In our example `equipment` is safe to share — it only contains `String` and `String?`,
both immutable. But `skills` and `attributes` are mutable collections and must be copied explicitly.

---

## Shallow Copy vs Deep Copy — Summary

| | Shallow Copy | Deep Copy |
|---|---|---|
| Primitive fields | ✅ Independent | ✅ Independent |
| Immutable objects (`String`, `data class`) | ✅ Safe to share | ✅ Safe to share |
| Mutable collections (`MutableList`, `MutableMap`) | ❌ Shared reference | ✅ New copy |
| Nested mutable objects | ❌ Shared reference | ✅ Recursively copied |

---

## Prototype vs Other Creational Patterns

| | Prototype | Builder | Factory Method |
|---|---|---|---|
| **Starting point** | Existing object | Empty state | Nothing |
| **How** | Clone + modify | Step-by-step construction | Subclass decides the type |
| **Best for** | Many similar objects | Complex objects with many options | Decoupling creation from usage |
| **Cost** | Cheap (copy) | Medium | Depends on implementation |

---

*Part of the **Creational Patterns** series — Kotlin Edition*
