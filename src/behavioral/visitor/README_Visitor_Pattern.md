# Visitor — Behavioral Pattern (Kotlin)

## Intent

Visitor lets you **add new operations to existing objects without modifying them**. You separate the algorithm from the objects it operates on by placing it in a separate "visitor" class.

---

## When to Use

- When you need to perform many **unrelated operations** on an object structure without polluting their classes
- When the object structure is stable but you often need to add new operations
- When you want to gather related behavior into a single visitor class
- Classic examples: compilers (AST traversal), document exporters, shape renderers

## When NOT to Use

- When the object hierarchy changes frequently — adding a new element means updating **all** visitors

---

## Structure

```
ShapeVisitor              ← Visitor interface (one visit() per element type)
AreaCalculator            ← Concrete Visitor
PerimeterCalculator       ← Concrete Visitor
XmlExporter               ← Concrete Visitor
DrawVisitor               ← Concrete Visitor

Shape                     ← Element interface (accept())
Circle                    ← Concrete Element
Rectangle                 ← Concrete Element
Triangle                  ← Concrete Element
```

---

## The Double Dispatch Trick

```kotlin
// Without Visitor — you'd need instanceof checks everywhere:
fun calculateArea(shape: Shape) = when (shape) {
    is Circle    -> Math.PI * shape.radius * shape.radius
    is Rectangle -> shape.width * shape.height
    // add Triangle → modify this function
    // add Hexagon  → modify this function again
}

// With Visitor — adding a new operation = new Visitor class, zero changes to shapes:
class VolumeCalculator : ShapeVisitor {
    override fun visit(circle: Circle)       { ... }
    override fun visit(rectangle: Rectangle) { ... }
    override fun visit(triangle: Triangle)   { ... }
}
```

`accept()` in each element calls the right `visit()` overload — this is **double dispatch**: first dispatch on the element type, second on the visitor type.

---

## Full Example: Shapes & Operations

```kotlin
// ─── Visitor Interface ─────────────────────────────────────
interface ShapeVisitor {
    fun visit(circle: Circle)
    fun visit(rectangle: Rectangle)
    fun visit(triangle: Triangle)
}

// ─── Element Interface ─────────────────────────────────────
interface Shape {
    fun accept(visitor: ShapeVisitor)
}

// ─── Concrete Elements ─────────────────────────────────────
data class Circle(val radius: Double) : Shape {
    override fun accept(visitor: ShapeVisitor) = visitor.visit(this)
}

data class Rectangle(val width: Double, val height: Double) : Shape {
    override fun accept(visitor: ShapeVisitor) = visitor.visit(this)
}

data class Triangle(val base: Double, val height: Double, val sideA: Double, val sideB: Double) : Shape {
    override fun accept(visitor: ShapeVisitor) = visitor.visit(this)
}

// ─── Concrete Visitors ─────────────────────────────────────

// Visitor 1: Calculate area
class AreaCalculator : ShapeVisitor {
    var totalArea = 0.0
        private set

    override fun visit(circle: Circle) {
        val area = Math.PI * circle.radius * circle.radius
        totalArea += area
        println("  Circle    area: ${"%.2f".format(area)}")
    }

    override fun visit(rectangle: Rectangle) {
        val area = rectangle.width * rectangle.height
        totalArea += area
        println("  Rectangle area: ${"%.2f".format(area)}")
    }

    override fun visit(triangle: Triangle) {
        val area = 0.5 * triangle.base * triangle.height
        totalArea += area
        println("  Triangle  area: ${"%.2f".format(area)}")
    }
}

// Visitor 2: Calculate perimeter
class PerimeterCalculator : ShapeVisitor {
    var totalPerimeter = 0.0
        private set

    override fun visit(circle: Circle) {
        val perimeter = 2 * Math.PI * circle.radius
        totalPerimeter += perimeter
        println("  Circle    perimeter: ${"%.2f".format(perimeter)}")
    }

    override fun visit(rectangle: Rectangle) {
        val perimeter = 2 * (rectangle.width + rectangle.height)
        totalPerimeter += perimeter
        println("  Rectangle perimeter: ${"%.2f".format(perimeter)}")
    }

    override fun visit(triangle: Triangle) {
        val perimeter = triangle.base + triangle.sideA + triangle.sideB
        totalPerimeter += perimeter
        println("  Triangle  perimeter: ${"%.2f".format(perimeter)}")
    }
}

// Visitor 3: Export to XML
class XmlExporter : ShapeVisitor {
    private val sb = StringBuilder()

    override fun visit(circle: Circle) {
        sb.appendLine("""  <circle radius="${circle.radius}"/>""")
    }

    override fun visit(rectangle: Rectangle) {
        sb.appendLine("""  <rectangle width="${rectangle.width}" height="${rectangle.height}"/>""")
    }

    override fun visit(triangle: Triangle) {
        sb.appendLine("""  <triangle base="${triangle.base}" height="${triangle.height}"/>""")
    }

    fun getXml() = "<shapes>\n$sb</shapes>"
}

// Visitor 4: Draw shapes
class DrawVisitor(private val color: String = "black") : ShapeVisitor {
    override fun visit(circle: Circle) =
        println("  🔵 Drawing circle r=${circle.radius} in $color")

    override fun visit(rectangle: Rectangle) =
        println("  🟥 Drawing rectangle ${rectangle.width}×${rectangle.height} in $color")

    override fun visit(triangle: Triangle) =
        println("  🔺 Drawing triangle base=${triangle.base} in $color")
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val shapes: List<Shape> = listOf(
        Circle(radius = 5.0),
        Rectangle(width = 4.0, height = 6.0),
        Triangle(base = 3.0, height = 4.0, sideA = 4.0, sideB = 5.0)
    )

    println("════ Area ══════════════════════════════════════")
    val area = AreaCalculator()
    shapes.forEach { it.accept(area) }
    println("  Total: ${"%.2f".format(area.totalArea)}")

    println("\n════ Perimeter ═════════════════════════════════")
    val perimeter = PerimeterCalculator()
    shapes.forEach { it.accept(perimeter) }
    println("  Total: ${"%.2f".format(perimeter.totalPerimeter)}")

    println("\n════ Draw ══════════════════════════════════════")
    shapes.forEach { it.accept(DrawVisitor("blue")) }

    println("\n════ XML Export ════════════════════════════════")
    val xml = XmlExporter()
    shapes.forEach { it.accept(xml) }
    println(xml.getXml())
}
```

**Output:**
```
════ Area ══════════════════════════════════════
  Circle    area: 78.54
  Rectangle area: 24.00
  Triangle  area: 6.00
  Total: 108.54

════ Perimeter ═════════════════════════════════
  Circle    perimeter: 31.42
  Rectangle perimeter: 20.00
  Triangle  perimeter: 12.00
  Total: 63.42

════ Draw ══════════════════════════════════════
  🔵 Drawing circle r=5.0 in blue
  🟥 Drawing rectangle 4.0×6.0 in blue
  🔺 Drawing triangle base=3.0 in blue

════ XML Export ════════════════════════════════
<shapes>
  <circle radius="5.0"/>
  <rectangle width="4.0" height="6.0"/>
  <triangle base="3.0" height="4.0"/>
</shapes>
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Visitor** | `ShapeVisitor` | Interface with one `visit()` per element type |
| **Concrete Visitor** | `AreaCalculator`, `DrawVisitor`, ... | Implements operation for each element type |
| **Element** | `Shape` | Interface with `accept(visitor)` |
| **Concrete Element** | `Circle`, `Rectangle`, `Triangle` | Calls `visitor.visit(this)` in `accept()` |
| **Client** | `main()` | Iterates elements, applies visitors |

---

## Visitor vs Other Patterns

| | Visitor | Iterator | Strategy |
|---|---|---|---|
| **Purpose** | Add operations to elements | Traverse a collection | Swap algorithm |
| **Open for** | New operations | New traversals | New algorithms |
| **Closed for** | New element types | Collection internals | — |
| **Double dispatch** | ✅ Yes | ❌ | ❌ |

---

## Behavioral Patterns — Complete Overview

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |
| **Command** | Encapsulates a request as an object with undo/redo support |
| **Iterator** | Sequentially accesses elements without exposing collection internals |
| **Mediator** | Centralizes communication between objects to reduce coupling |
| **Memento** | Saves and restores object state without breaking encapsulation |
| **Observer** | Notifies all subscribers automatically when subject state changes |
| **State** | Changes object behavior when internal state changes |
| **Strategy** | Selects algorithm at runtime by swapping interchangeable strategies |
| **Template Method** | Defines algorithm skeleton, defers variable steps to subclasses |
| **Visitor** | Adds new operations to objects without modifying them |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
