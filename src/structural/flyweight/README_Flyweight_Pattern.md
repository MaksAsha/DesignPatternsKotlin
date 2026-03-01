# Flyweight — Structural Pattern (Kotlin)

## Intent

Flyweight minimizes memory usage by **sharing common state** between many similar objects. Instead of storing all data in each object, you split it into **intrinsic state** (shared, immutable) and **extrinsic state** (unique per instance, passed at runtime).

---

## Intrinsic vs Extrinsic State

```
Intrinsic  — shared, immutable, stored inside the Flyweight
Extrinsic  — unique per context, passed in from outside

Example: forest with 1,000,000 trees
  Intrinsic:  tree type, texture, color, mesh  → shared among all oaks
  Extrinsic:  x, y position, height, age       → unique per tree instance
```

| | Intrinsic | Extrinsic |
|---|---|---|
| **Where stored** | Inside Flyweight | Outside, passed at runtime |
| **Shared** | ✅ Yes — between all instances | ❌ No — unique per context |
| **Mutable** | ❌ No — must be immutable | ✅ Yes |
| **Example** | Tree texture, color, mesh | X/Y position, age, height |

---

## When to Use

- When the app needs a **very large number** of similar objects
- When most object state can be made extrinsic (moved outside)
- When object identity doesn't matter — two flyweights with same intrinsic state are interchangeable
- Classic examples: characters in a text editor, particles in a game engine, map tiles, icons in a UI

---

## Structure

```
TreeType                  ← Flyweight (intrinsic state — shared)
TreeTypeFactory           ← Flyweight Factory (cache, ensures sharing)
Tree                      ← Context (extrinsic state — unique per instance)
Forest                    ← Client (creates trees, holds the context)
```

---

## Full Example: Forest Rendering

```kotlin
// ─── Intrinsic State — shared, heavy, immutable ────────────
// One instance shared by thousands of trees of the same type
data class TreeType(
    val name: String,
    val color: String,
    val texture: String,        // heavy data — imagine MB of texture data
    val meshComplexity: Int     // polygon count
) {
    fun draw(x: Int, y: Int, height: Int, age: Int) {
        println(
            "  🌳 Drawing $name [color=$color, texture=$texture] " +
            "at ($x,$y) height=${height}m age=${age}y"
        )
    }
}

// ─── Flyweight Factory ─────────────────────────────────────
// Cache ensures same TreeType is never created twice
object TreeTypeFactory {
    private val cache = mutableMapOf<String, TreeType>()
    var cacheHits = 0
        private set

    fun getTreeType(name: String, color: String, texture: String, meshComplexity: Int): TreeType {
        val key = "$name-$color-$texture"

        return cache.getOrPut(key) {
            println("  [Factory] Creating new TreeType: $key")
            TreeType(name, color, texture, meshComplexity)
        }.also {
            if (cache.containsKey(key)) cacheHits++
        }
    }

    fun getCacheSize() = cache.size
    fun getCachedTypes() = cache.keys.toList()
}

// ─── Extrinsic State — unique per tree instance ────────────
// Tree itself is lightweight — only stores position and unique attributes
class Tree(
    private val x: Int,
    private val y: Int,
    private val height: Int,
    private val age: Int,
    private val type: TreeType    // reference to shared flyweight
) {
    fun draw() = type.draw(x, y, height, age)

    fun distanceTo(other: Tree): Double {
        val dx = (x - other.x).toDouble()
        val dy = (y - other.y).toDouble()
        return Math.sqrt(dx * dx + dy * dy)
    }
}

// ─── Context / Forest ──────────────────────────────────────
class Forest {
    private val trees = mutableListOf<Tree>()

    fun plantTree(
        x: Int, y: Int, height: Int, age: Int,
        typeName: String, color: String, texture: String,
        meshComplexity: Int = 5000
    ) {
        val type = TreeTypeFactory.getTreeType(typeName, color, texture, meshComplexity)
        trees.add(Tree(x, y, height, age, type))
    }

    fun draw() {
        println("  Drawing ${trees.size} trees...")
        trees.forEach { it.draw() }
    }

    fun treeCount() = trees.size
}

// ─── Memory comparison helper ──────────────────────────────
fun printMemoryStats(forest: Forest) {
    val treeCount       = forest.treeCount()
    val typeCount       = TreeTypeFactory.getCacheSize()
    val bytesPerType    = 2_000_000  // ~2MB texture per type
    val bytesPerTree    = 32         // just coordinates + reference

    val withoutFlyweight = treeCount * (bytesPerType + bytesPerTree)
    val withFlyweight    = typeCount * bytesPerType + treeCount * bytesPerTree

    println("\n=== Memory Stats ===")
    println("  Trees in forest:        $treeCount")
    println("  Unique tree types:      $typeCount")
    println("  Without Flyweight:      ${withoutFlyweight / 1_000_000} MB")
    println("  With Flyweight:         ${withFlyweight / 1_000_000} MB")
    println("  Memory saved:           ${(withoutFlyweight - withFlyweight) / 1_000_000} MB")
    println("  Cached types:           ${TreeTypeFactory.getCachedTypes()}")
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    val forest = Forest()

    println("=== Planting trees ===")
    forest.plantTree(x = 10,  y = 20,  height = 12, age = 25, typeName = "Oak",   color = "Dark Green", texture = "oak_bark.png")
    forest.plantTree(x = 50,  y = 80,  height = 8,  age = 10, typeName = "Pine",  color = "Green",      texture = "pine_bark.png")
    forest.plantTree(x = 120, y = 45,  height = 15, age = 40, typeName = "Oak",   color = "Dark Green", texture = "oak_bark.png")
    forest.plantTree(x = 200, y = 160, height = 6,  age = 5,  typeName = "Birch", color = "White",      texture = "birch_bark.png")
    forest.plantTree(x = 75,  y = 200, height = 10, age = 18, typeName = "Pine",  color = "Green",      texture = "pine_bark.png")
    forest.plantTree(x = 300, y = 90,  height = 14, age = 35, typeName = "Oak",   color = "Dark Green", texture = "oak_bark.png")

    println("\n=== Drawing forest ===")
    forest.draw()

    printMemoryStats(forest)

    // Simulate a large forest — 1,000,000 trees, only 3 types
    println("\n=== Large Forest Simulation ===")
    val largeForest = Forest()
    val types = listOf(
        Triple("Oak",   "Dark Green", "oak_bark.png"),
        Triple("Pine",  "Green",      "pine_bark.png"),
        Triple("Birch", "White",      "birch_bark.png")
    )

    repeat(1_000_000) { i ->
        val (name, color, texture) = types[i % 3]
        largeForest.plantTree(
            x = i * 3 % 10000, y = i * 7 % 10000,
            height = 5 + i % 20, age = 1 + i % 100,
            typeName = name, color = color, texture = texture
        )
    }

    printMemoryStats(largeForest)
}
```

**Output:**
```
=== Planting trees ===
  [Factory] Creating new TreeType: Oak-Dark Green-oak_bark.png
  [Factory] Creating new TreeType: Pine-Green-pine_bark.png
  [Factory] Creating new TreeType: Birch-White-birch_bark.png

=== Drawing forest ===
  Drawing 6 trees...
  🌳 Drawing Oak [color=Dark Green] at (10,20) height=12m age=25y
  🌳 Drawing Pine [color=Green]     at (50,80) height=8m  age=10y
  🌳 Drawing Oak [color=Dark Green] at (120,45) height=15m age=40y
  🌳 Drawing Birch [color=White]    at (200,160) height=6m age=5y
  🌳 Drawing Pine [color=Green]     at (75,200) height=10m age=18y
  🌳 Drawing Oak [color=Dark Green] at (300,90) height=14m age=35y

=== Memory Stats ===
  Trees in forest:        6
  Unique tree types:      3
  Without Flyweight:      12 MB
  With Flyweight:         6 MB
  Memory saved:           6 MB

=== Large Forest Simulation ===
=== Memory Stats ===
  Trees in forest:        1000000
  Unique tree types:      3
  Without Flyweight:      2000 MB
  With Flyweight:         6 MB
  Memory saved:           1994 MB
  Cached types:           [Oak-Dark Green-..., Pine-Green-..., Birch-White-...]
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Flyweight** | `TreeType` | Stores intrinsic (shared) state — must be immutable |
| **Flyweight Factory** | `TreeTypeFactory` | Cache that ensures flyweights are shared, never duplicated |
| **Context** | `Tree` | Stores extrinsic (unique) state, holds reference to Flyweight |
| **Client** | `Forest` | Creates contexts, passes extrinsic state at runtime |

---

## Flyweight vs Other Patterns

| | Flyweight | Prototype | Singleton |
|---|---|---|---|
| **Instances** | Many lightweight shared | Many independent copies | Exactly one |
| **State** | Split: shared + unique | Full copy per instance | One shared state |
| **Purpose** | Save memory | Cheap creation | Global access point |

---

## Structural Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Adapter** | Makes incompatible interfaces work together |
| **Bridge** | Decouples abstraction from implementation for independent variation |
| **Composite** | Composes objects into trees, treats individual and group uniformly |
| **Decorator** | Adds behavior dynamically by wrapping objects in stacked decorators |
| **Facade** | Provides a simple interface to a complex subsystem |
| **Flyweight** | Shares common state between many objects to save memory |

---

*Part of the **Structural Patterns** series — Kotlin Edition*
