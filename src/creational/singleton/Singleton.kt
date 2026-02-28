package creational.singleton

// ─── Singleton 1: App Configuration ───────────────────────
// object keyword — the simplest and most idiomatic Singleton in Kotlin
// Created lazily on first access, thread-safe by the JVM class loader
object AppConfig {
    val appName: String = "MyApp"
    val version: String = "1.0.0"
    var debugMode: Boolean = false
    var maxConnections: Int = 10
    var apiBaseUrl: String = "https://api.example.com"

    fun printConfig() {
        println("""
            ┌─── App Configuration ────────────────────┐
            │ App:             $appName v$version
            │ Debug Mode:      $debugMode
            │ Max Connections: $maxConnections
            │ API URL:         $apiBaseUrl
            └──────────────────────────────────────────┘
        """.trimIndent())
    }
}

// ─── Singleton 2: Logger ───────────────────────────────────
// object with state and behavior — still just one instance
enum class LogLevel { DEBUG, INFO, WARNING, ERROR }

object Logger {
    private val logs = mutableListOf<String>()
    var minLevel: LogLevel = LogLevel.INFO

    fun log(level: LogLevel, message: String) {
        if (level >= minLevel) {
            val entry = "[${level.name}] $message"
            logs.add(entry)
            println(entry)
        }
    }

    fun debug(message: String)   = log(LogLevel.DEBUG, message)
    fun info(message: String)    = log(LogLevel.INFO, message)
    fun warning(message: String) = log(LogLevel.WARNING, message)
    fun error(message: String)   = log(LogLevel.ERROR, message)

    fun printHistory() {
        println("\n─── Log History (${logs.size} entries) ───")
        logs.forEach { println("  $it") }
    }
}

// ─── Singleton 3: Database Connection Pool ─────────────────
// Lazy initialization with custom logic — use companion object + lazy delegate
class DatabasePool private constructor() {

    private val connections = mutableListOf<String>()
    private var activeConnections = 0

    init {
        // Expensive setup runs only once
        println("[DB] Initializing connection pool...")
        repeat(AppConfig.maxConnections) { i ->
            connections.add("Connection-$i")
        }
        println("[DB] Pool ready with ${connections.size} connections")
    }

    fun acquire(): String? {
        return if (activeConnections < connections.size) {
            activeConnections++
            val conn = connections[activeConnections - 1]
            Logger.debug("Acquired $conn (active: $activeConnections)")
            conn
        } else {
            Logger.warning("Connection pool exhausted!")
            null
        }
    }

    fun release(connection: String) {
        activeConnections--
        Logger.debug("Released $connection (active: $activeConnections)")
    }

    fun status() = println("[DB] Active connections: $activeConnections / ${connections.size}")

    companion object {
        // Lazy + thread-safe — initialized only when first accessed
        val instance: DatabasePool by lazy { DatabasePool() }
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    // ── Configure the app ──────────────────────────────────
    AppConfig.debugMode = true
    AppConfig.apiBaseUrl = "https://api.production.com"
    AppConfig.printConfig()

    // ── Enable debug logging ───────────────────────────────
    Logger.minLevel = LogLevel.DEBUG
    Logger.info("Application started")

    // ── Verify Singleton identity ──────────────────────────
    // No matter how many times you reference it — same instance
    val config1 = AppConfig
    val config2 = AppConfig
    println("\n=== Same instance? ${config1 === config2} ===") // true

    val pool1 = DatabasePool.instance
    val pool2 = DatabasePool.instance
    println("=== Same DB pool? ${pool1 === pool2} ===\n") // true

    // ── Use the connection pool ────────────────────────────
    val conn1 = DatabasePool.instance.acquire()
    val conn2 = DatabasePool.instance.acquire()
    DatabasePool.instance.status()

    conn1?.let { DatabasePool.instance.release(it) }
    DatabasePool.instance.status()

    // ── All logs collected in one place ───────────────────
    Logger.info("Application shutting down")
    Logger.printHistory()
}