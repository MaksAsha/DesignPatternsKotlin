package behavioral.visitor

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

// Visitor 3: Export to different formats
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