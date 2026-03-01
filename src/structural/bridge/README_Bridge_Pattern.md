# Bridge — Structural Pattern (Kotlin)

## Intent

Bridge **decouples abstraction from implementation** so that both can vary independently. Instead of building a large inheritance hierarchy, you split the class into two separate hierarchies connected by a reference — the "bridge".

---

## The Problem Without Bridge

```kotlin
// ❌ Explosion of subclasses — every combination needs its own class
class CircleWithOpenGL
class CircleWithVulkan
class CircleWithMetal
class RectangleWithOpenGL
class RectangleWithVulkan
class RectangleWithMetal
class TriangleWithOpenGL
// ... N shapes × M renderers = N×M classes
```

With Bridge, this becomes `N + M` classes instead of `N × M`.

```
         OpenGL   Vulkan   SVG   ← add Metal → only 1 new class
Circle     ✅       ✅      ✅         ✅
Rectangle  ✅       ✅      ✅         ✅
Triangle   ✅       ✅      ✅         ✅
↑ add Ellipse → only 1 new class
```

---

## When to Use

- When you want to avoid a permanent binding between abstraction and implementation
- When both abstraction and implementation should be extensible independently
- When changes in the implementation should not impact client code
- When you have a proliferation of classes due to N×M combinations

---

## Structure

```
Renderer                  ← Implementation interface
OpenGLRenderer            ← Concrete Implementation
VulkanRenderer            ← Concrete Implementation
SVGRenderer               ← Concrete Implementation

Shape(renderer)           ← Abstraction (holds reference = the bridge)
Circle                    ← Refined Abstraction
Rectangle                 ← Refined Abstraction
Triangle                  ← Refined Abstraction
```

The bridge is simply the **`renderer` reference** held inside `Shape`.

---

## Full Example: Shapes & Renderers

```kotlin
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
```

**Output:**
```
════ OpenGL ════════════════════════════════
Drawing Circle(center=(0.0,0.0), radius=5.0)
  [OpenGL] glDrawCircle(center=(0.0,0.0), r=5.0)
Drawing Rectangle(origin=(10.0,10.0), size=100.0x50.0)
  [OpenGL] glDrawRect(origin=(10.0,10.0), size=100.0x50.0)
Drawing Triangle((0.0,0.0), (50.0,0.0), (25.0,43.0))
  [OpenGL] glDrawTriangle((0.0,0.0), (50.0,0.0), (25.0,43.0))

════ Vulkan ════════════════════════════════
Drawing Circle(center=(0.0,0.0), radius=5.0)
  [Vulkan] vkCmdDrawCircle(pos=[0.0,0.0], radius=5.0)
...

════ SVG ═══════════════════════════════════
Drawing Circle(center=(0.0,0.0), radius=5.0)
  [SVG] <circle cx="0.0" cy="0.0" r="5.0"/>
...

════ Resize Demo ═══════════════════════════
Original:
  [SVG] <circle cx="0.0" cy="0.0" r="10.0"/>
Resized x2.5:
  [SVG] <circle cx="0.0" cy="0.0" r="25.0"/>
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Abstraction** | `Shape` | High-level control, holds reference to Implementation |
| **Refined Abstraction** | `Circle`, `Rectangle`, `Triangle` | Extend Abstraction with specific behavior |
| **Implementation** | `Renderer` | Interface for the implementation side |
| **Concrete Implementation** | `OpenGLRenderer`, `VulkanRenderer`, `SVGRenderer` | Platform-specific rendering logic |

---

## Bridge vs Adapter

| | Bridge | Adapter |
|---|---|---|
| **Purpose** | Designed upfront to allow independent variation | Applied after the fact to fix incompatible interfaces |
| **Structure** | Two hierarchies linked by composition | One wrapper around one incompatible class |
| **Interface** | Both sides can evolve freely | Adaptee interface is fixed |
| **When** | You anticipate N×M combinations | You have an existing mismatch to fix |

---

## Structural Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Adapter** | Makes incompatible interfaces work together |
| **Bridge** | Decouples abstraction from implementation for independent variation |

---

*Part of the **Structural Patterns** series — Kotlin Edition*
