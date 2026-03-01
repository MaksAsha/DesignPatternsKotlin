# Singleton — Creational Pattern (Kotlin)

## Intent

Singleton ensures a class has **only one instance** and provides a global access point to it. The instance is created once and reused everywhere.

---

## When to Use

- Global shared state: config, logger, cache, theme
- Expensive resources that should exist only once: DB pool, thread pool, HTTP client
- Coordinator objects: event bus, service locator

## When NOT to Use

- When it makes unit testing hard — Singletons are notoriously difficult to mock
- When the "single instance" requirement might change — consider Dependency Injection instead
- When it introduces hidden global state that makes code hard to reason about

---

## Three Kotlin Approaches

### 1. `object` — idiomatic, always try this first

```kotlin
object AppConfig {
    val version = "1.0.0"
}
// Usage: AppConfig.version
```

JVM guarantees thread-safety and lazy initialization via the class loader. As simple as it gets.

### 2. `companion object` + `lazy` — when custom init logic is needed

```kotlin
class DatabasePool private constructor() {
    companion object {
        val instance: DatabasePool by lazy { DatabasePool() }
    }
}
// Usage: DatabasePool.instance
```

`lazy` uses `LazyThreadSafetyMode.SYNCHRONIZED` by default — thread-safe out of the box.

### 3. Double-checked locking — only for Java interop

```kotlin
class LegacySingleton private constructor() {
    companion object {
        @Volatile
        private var instance: LegacySingleton? = null

        fun getInstance(): LegacySingleton =
            instance ?: synchronized(this) {
                instance ?: LegacySingleton().also { instance = it }
            }
    }
}
```

Rarely needed — only when working with Java code that expects a `getInstance()` method.

---

## Approach Comparison

| Approach | Thread-safe | Lazy | Custom init logic | Java interop |
|---|---|---|---|---|
| `object` | ✅ | ✅ | Limited | `AppConfig.INSTANCE` |
| `companion object` + `lazy` | ✅ | ✅ | ✅ | `Class.Companion.getInstance()` |
| Double-checked locking | ✅ | ✅ | ✅ | ✅ `Class.getInstance()` |

---

## Full Example: Config, Logger & DB Pool

```kotlin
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
```

**Output:**
```
┌─── App Configuration ────────────────────┐
│ App:             MyApp v1.0.0
│ Debug Mode:      true
│ Max Connections: 10
│ API URL:         https://api.production.com
└──────────────────────────────────────────┘

=== Same instance? true ===
=== Same DB pool? true ===

[DB] Initializing connection pool...
[DB] Pool ready with 10 connections
[DEBUG] Acquired Connection-0 (active: 1)
[DEBUG] Acquired Connection-1 (active: 2)
[DB] Active connections: 2 / 10
[DEBUG] Released Connection-0 (active: 1)
[DB] Active connections: 1 / 10
[INFO] Application shutting down

─── Log History ───
  [INFO] Application started
  [DEBUG] Acquired Connection-0 (active: 1)
  [DEBUG] Acquired Connection-1 (active: 2)
  [DEBUG] Released Connection-0 (active: 1)
  [INFO] Application shutting down
```

---

## Singleton vs Other Creational Patterns

| | Singleton | Prototype | Builder |
|---|---|---|---|
| **Instances** | Exactly one | Many independent copies | One complex object per build |
| **Purpose** | Shared global access | Cheap object creation | Step-by-step construction |
| **State** | Shared across all users | Each clone has own state | Fresh state per build |
| **Testing** | ❌ Hard to mock | ✅ Easy | ✅ Easy |

---

## Creational Patterns — Complete Overview

| Pattern | Problem it solves |
|---|---|
| **Factory Method** | Delegates instantiation to subclasses |
| **Abstract Factory** | Creates families of related objects |
| **Builder** | Constructs complex objects step by step |
| **Prototype** | Clones existing objects instead of creating from scratch |
| **Singleton** | Guarantees a single shared instance |

---

*Part of the **Creational Patterns** series — Kotlin Edition*
