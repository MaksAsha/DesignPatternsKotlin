package structural.composite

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
    val readme    = File("README.md", size = 18, extension = "md")
    val resources = root  // reusing root as example

    // Same call — doesn't matter if it's a file or a folder
    println("Single file size:  ${readme.size} KB")
    println("Entire tree size:  ${resources.size} KB")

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