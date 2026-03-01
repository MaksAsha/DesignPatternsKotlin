package structural.flyweight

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

    fun plantTree(x: Int, y: Int, height: Int, age: Int,
                  typeName: String, color: String, texture: String, meshComplexity: Int = 5000) {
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

    // Plant 6 trees of only 3 types — factory reuses TreeType instances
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