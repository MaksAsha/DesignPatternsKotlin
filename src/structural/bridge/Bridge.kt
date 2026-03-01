package structural.bridge

// ─── Implementation Interface (one side of the bridge) ─────
interface Renderer {
    fun renderCircle(x: Double, y: Double, radius: Double)
    fun renderRectangle(x: Double, y: Double, width: Double, height: Double)
    fun renderTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double)
}

// ─── Concrete Implementations ──────────────────────────────
class OpenGLRenderer : Renderer {
    override fun renderCircle(x: Double, y: Double, radius: Double) {
        println("  [OpenGL] glDrawCircle(center=($x,$y), r=$radius)")
    }
    override fun renderRectangle(x: Double, y: Double, width: Double, height: Double) {
        println("  [OpenGL] glDrawRect(origin=($x,$y), size=${width}x${height})")
    }
    override fun renderTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double) {
        println("  [OpenGL] glDrawTriangle(($x1,$y1), ($x2,$y2), ($x3,$y3))")
    }
}

class VulkanRenderer : Renderer {
    override fun renderCircle(x: Double, y: Double, radius: Double) {
        println("  [Vulkan] vkCmdDrawCircle(pos=[$x,$y], radius=$radius)")
    }
    override fun renderRectangle(x: Double, y: Double, width: Double, height: Double) {
        println("  [Vulkan] vkCmdDrawRect(pos=[$x,$y], w=$width, h=$height)")
    }
    override fun renderTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double) {
        println("  [Vulkan] vkCmdDrawTriangle(v0=[$x1,$y1], v1=[$x2,$y2], v2=[$x3,$y3])")
    }
}

class SVGRenderer : Renderer {
    override fun renderCircle(x: Double, y: Double, radius: Double) {
        println("""  [SVG] <circle cx="$x" cy="$y" r="$radius"/>""")
    }
    override fun renderRectangle(x: Double, y: Double, width: Double, height: Double) {
        println("""  [SVG] <rect x="$x" y="$y" width="$width" height="$height"/>""")
    }
    override fun renderTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double) {
        println("""  [SVG] <polygon points="$x1,$y1 $x2,$y2 $x3,$y3"/>""")
    }
}

// ─── Abstraction (other side of the bridge) ────────────────
// Holds a reference to Renderer — this IS the bridge
abstract class Shape(protected val renderer: Renderer) {
    abstract fun draw()
    abstract fun resize(factor: Double): Shape
    abstract fun describe(): String
}

// ─── Refined Abstractions ──────────────────────────────────
class Circle(
    private val x: Double,
    private val y: Double,
    private val radius: Double,
    renderer: Renderer
) : Shape(renderer) {

    override fun draw() {
        println("Drawing ${describe()}")
        renderer.renderCircle(x, y, radius)
    }

    // Returns a new shape with the same renderer — bridge is preserved
    override fun resize(factor: Double) = Circle(x, y, radius * factor, renderer)

    override fun describe() = "Circle(center=($x,$y), radius=$radius)"
}

class Rectangle(
    private val x: Double,
    private val y: Double,
    private val width: Double,
    private val height: Double,
    renderer: Renderer
) : Shape(renderer) {

    override fun draw() {
        println("Drawing ${describe()}")
        renderer.renderRectangle(x, y, width, height)
    }

    override fun resize(factor: Double) = Rectangle(x, y, width * factor, height * factor, renderer)

    override fun describe() = "Rectangle(origin=($x,$y), size=${width}x${height})"
}

class Triangle(
    private val x1: Double, private val y1: Double,
    private val x2: Double, private val y2: Double,
    private val x3: Double, private val y3: Double,
    renderer: Renderer
) : Shape(renderer) {

    override fun draw() {
        println("Drawing ${describe()}")
        renderer.renderTriangle(x1, y1, x2, y2, x3, y3)
    }

    override fun resize(factor: Double) = Triangle(
        x1 * factor, y1 * factor,
        x2 * factor, y2 * factor,
        x3 * factor, y3 * factor,
        renderer
    )

    override fun describe() = "Triangle(($x1,$y1), ($x2,$y2), ($x3,$y3))"
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    // Swap renderers freely — shapes don't change
    val renderers = mapOf(
        "OpenGL" to OpenGLRenderer(),
        "Vulkan" to VulkanRenderer(),
        "SVG"    to SVGRenderer()
    )

    renderers.forEach { (name, renderer) ->
        println("\n════ $name ════════════════════════════════")

        val shapes: List<Shape> = listOf(
            Circle(0.0, 0.0, 5.0, renderer),
            Rectangle(10.0, 10.0, 100.0, 50.0, renderer),
            Triangle(0.0, 0.0, 50.0, 0.0, 25.0, 43.0, renderer)
        )

        shapes.forEach { it.draw() }
    }

    // Resize — same renderer, new dimensions
    println("\n════ Resize Demo ═══════════════════════════")
    val original = Circle(0.0, 0.0, 10.0, SVGRenderer())
    val resized  = original.resize(2.5)

    println("Original:")
    original.draw()
    println("Resized x2.5:")
    resized.draw()
}

