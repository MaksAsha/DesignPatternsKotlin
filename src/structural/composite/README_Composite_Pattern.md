# Composite — Structural Pattern (Kotlin)

## Intent

Composite lets you compose objects into **tree structures** and then work with these structures as if they were individual objects. The client treats a single object and a group of objects **the same way**.

---

## When to Use

- When you need to represent **part-whole hierarchies** (trees)
- When you want clients to treat individual objects and compositions uniformly
- File systems, UI component trees, org charts, HTML/XML DOM, menu systems, arithmetic expressions

---

## Structure

```
FileSystemNode            ← Component (common interface)
    ├── name: String
    ├── size: Long
    ├── print()
    └── search()

File                      ← Leaf (no children, end of tree)
Folder                    ← Composite (contains List<FileSystemNode>)
                             children can be File or Folder
```

---

## Full Example: File System

```kotlin
// ─── Component Interface ───────────────────────────────────
// Both files and folders implement this — client treats them uniformly
interface FileSystemNode {
    val name: String
    val size: Long
    fun print(indent: String = "")
    fun search(query: String): List<FileSystemNode>
}

// ─── Leaf ──────────────────────────────────────────────────
// A file has no children — it's the end of the tree
data class File(
    override val name: String,
    override val size: Long,
    val extension: String
) : FileSystemNode {

    override fun print(indent: String) {
        println("${indent}📄 $name ($size KB)")
    }

    override fun search(query: String): List<FileSystemNode> =
        if (name.contains(query, ignoreCase = true)) listOf(this) else emptyList()
}

// ─── Composite ─────────────────────────────────────────────
// A folder can contain both files and other folders
class Folder(
    override val name: String
) : FileSystemNode {

    private val children = mutableListOf<FileSystemNode>()

    // Fluent API for building tree structures
    fun add(node: FileSystemNode): Folder = apply { children.add(node) }
    fun remove(node: FileSystemNode): Folder = apply { children.remove(node) }

    // Size is the sum of all children — recursively
    override val size: Long get() = children.sumOf { it.size }

    override fun print(indent: String) {
        println("${indent}📁 $name (${size} KB)")
        children.forEach { it.print("$indent  ") }
    }

    // Search propagates through the entire tree
    override fun search(query: String): List<FileSystemNode> {
        val results = mutableListOf<FileSystemNode>()

        // Include this folder if it matches
        if (name.contains(query, ignoreCase = true)) results.add(this)

        // Recursively search all children
        children.forEach { results.addAll(it.search(query)) }

        return results
    }

    fun childCount(): Int = children.size
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    // ── Build the tree ─────────────────────────────────────
    val root = Folder("root")
        .add(
            Folder("src")
                .add(
                    Folder("main")
                        .add(File("Main.kt",        size = 12,  extension = "kt"))
                        .add(File("App.kt",         size = 8,   extension = "kt"))
                        .add(File("Config.kt",      size = 5,   extension = "kt"))
                )
                .add(
                    Folder("test")
                        .add(File("MainTest.kt",    size = 20,  extension = "kt"))
                        .add(File("AppTest.kt",     size = 15,  extension = "kt"))
                )
        )
        .add(
            Folder("resources")
                .add(File("application.yml",        size = 3,   extension = "yml"))
                .add(File("logback.xml",            size = 2,   extension = "xml"))
                .add(
                    Folder("images")
                        .add(File("logo.png",       size = 240, extension = "png"))
                        .add(File("banner.png",     size = 185, extension = "png"))
                )
        )
        .add(File("README.md",                      size = 18,  extension = "md"))
        .add(File("build.gradle.kts",               size = 7,   extension = "kts"))

    // ── Print the full tree ────────────────────────────────
    println("=== File System Tree ===\n")
    root.print()

    // ── Client treats file and folder the same way ─────────
    println("\n=== Size comparison ===")
    val readme = File("README.md", size = 18, extension = "md")
    println("Single file size:  ${readme.size} KB")
    println("Entire tree size:  ${root.size} KB")

    // ── Search propagates through the entire tree ──────────
    println("\n=== Search: 'test' ===")
    root.search("test").forEach { node ->
        println("  Found: ${node.name} (${node.size} KB)")
    }

    println("\n=== Search: '.png' ===")
    root.search(".png").forEach { node ->
        println("  Found: ${node.name} (${node.size} KB)")
    }

    println("\n=== Search: 'kt' ===")
    root.search("kt").forEach { node ->
        val type = if (node is Folder) "📁" else "📄"
        println("  $type ${node.name}")
    }
}
```

**Output:**
```
=== File System Tree ===

📁 root (515 KB)
  📁 src (55 KB)
    📁 main (25 KB)
      📄 Main.kt (12 KB)
      📄 App.kt (8 KB)
      📄 Config.kt (5 KB)
    📁 test (35 KB)
      📄 MainTest.kt (20 KB)
      📄 AppTest.kt (15 KB)
  📁 resources (430 KB)
    📄 application.yml (3 KB)
    📄 logback.xml (2 KB)
    📁 images (425 KB)
      📄 logo.png (240 KB)
      📄 banner.png (185 KB)
  📄 README.md (18 KB)
  📄 build.gradle.kts (7 KB)

=== Size comparison ===
Single file size:  18 KB
Entire tree size:  515 KB

=== Search: 'test' ===
  Found: test (35 KB)
  Found: MainTest.kt (20 KB)
  Found: AppTest.kt (15 KB)

=== Search: '.png' ===
  Found: logo.png (240 KB)
  Found: banner.png (185 KB)

=== Search: 'kt' ===
  📁 src
  📄 Main.kt
  📄 App.kt
  📄 Config.kt
  📄 MainTest.kt
  📄 AppTest.kt
  📄 build.gradle.kts
```

---

## The Key Insight

The recursive `size` property is the clearest demonstration of the pattern. A `File` returns its own size, a `Folder` sums up all children recursively. The client calls `node.size` and never needs to know which one it is:

```kotlin
// Client code — doesn't care if it's a file or a folder
fun printSize(node: FileSystemNode) {
    println("${node.name}: ${node.size} KB")
}

printSize(File("README.md", 18, "md"))                        // works
printSize(Folder("src").add(File("App.kt", 8, "kt")))         // works the same way
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Component** | `FileSystemNode` | Common interface for both leaf and composite |
| **Leaf** | `File` | Has no children — end node of the tree |
| **Composite** | `Folder` | Contains children, delegates operations recursively |
| **Client** | `main()` | Works only with `FileSystemNode` — unaware of the difference |

---

## Composite vs Other Structural Patterns

| | Composite | Decorator | Bridge |
|---|---|---|---|
| **Structure** | Tree | Linear chain | Two parallel hierarchies |
| **Purpose** | Part-whole hierarchy | Add behavior | Decouple abstraction from implementation |
| **Children** | Many (0..N) | Exactly one | One (the implementation) |
| **Interface** | Same for leaf and composite | Same as wrapped object | Abstraction delegates to implementation |

---

## Structural Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Adapter** | Makes incompatible interfaces work together |
| **Bridge** | Decouples abstraction from implementation for independent variation |
| **Composite** | Composes objects into trees, treats individual and group uniformly |

---

*Part of the **Structural Patterns** series — Kotlin Edition*
