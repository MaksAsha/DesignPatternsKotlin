# Creational Design Patterns — Kotlin

## Table of Contents
- [Factory Method](#factory-method)
- [Abstract Factory](#abstract-factory)
- [Factory Method vs Abstract Factory](#factory-method-vs-abstract-factory)

---

## Factory Method

### Intent

Factory Method defines an interface for creating an object, but lets subclasses decide which class to instantiate. The parent class **defers** object creation to its subclasses.

### When to Use

- When you don't know ahead of time what class you need to instantiate
- When you want subclasses to control which objects they create
- When you want to reuse existing objects instead of rebuilding them each time

### Structure

```
NotificationFactory          ← abstract Creator
    └── createNotification() ← Factory Method (abstract)
    └── notify()             ← uses the Factory Method internally

EmailNotificationFactory     ← Concrete Creator
SmsNotificationFactory       ← Concrete Creator
PushNotificationFactory      ← Concrete Creator

Notification                 ← Product (interface)
EmailNotification            ← Concrete Product
SmsNotification              ← Concrete Product
PushNotification             ← Concrete Product
```

### Example: Notification System

```kotlin
// ─── Product ───────────────────────────────────────────────
interface Notification {
    fun send(message: String)
}

class EmailNotification(private val email: String) : Notification {
    override fun send(message: String) {
        println("📧 Sending EMAIL to $email: \"$message\"")
    }
}

class SmsNotification(private val phone: String) : Notification {
    override fun send(message: String) {
        println("📱 Sending SMS to $phone: \"$message\"")
    }
}

class PushNotification(private val deviceToken: String) : Notification {
    override fun send(message: String) {
        println("🔔 Sending PUSH to device $deviceToken: \"$message\"")
    }
}

// ─── Creator ───────────────────────────────────────────────
abstract class NotificationFactory {
    // This is the Factory Method
    abstract fun createNotification(): Notification

    // Shared business logic uses the factory method
    fun notify(message: String) {
        val notification = createNotification()
        notification.send(message)
    }
}

// ─── Concrete Creators ─────────────────────────────────────
class EmailNotificationFactory(private val email: String) : NotificationFactory() {
    override fun createNotification(): Notification = EmailNotification(email)
}

class SmsNotificationFactory(private val phone: String) : NotificationFactory() {
    override fun createNotification(): Notification = SmsNotification(phone)
}

class PushNotificationFactory(private val token: String) : NotificationFactory() {
    override fun createNotification(): Notification = PushNotification(token)
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val factories: List<NotificationFactory> = listOf(
        EmailNotificationFactory("user@example.com"),
        SmsNotificationFactory("+66812345678"),
        PushNotificationFactory("abc-device-token-xyz")
    )

    factories.forEach { factory ->
        factory.notify("Your order has been shipped!")
    }
}
```

**Output:**
```
📧 Sending EMAIL to user@example.com: "Your order has been shipped!"
📱 Sending SMS to +66812345678: "Your order has been shipped!"
🔔 Sending PUSH to device abc-device-token-xyz: "Your order has been shipped!"
```

### Kotlin Idiomatic Alternative

In Kotlin, Factory Method is often simplified using a `companion object`, avoiding inheritance entirely:

```kotlin
interface Notification {
    fun send(message: String)

    companion object {
        // Idiomatic Kotlin factory via companion object
        fun create(type: String, target: String): Notification = when (type) {
            "email" -> EmailNotification(target)
            "sms"   -> SmsNotification(target)
            "push"  -> PushNotification(target)
            else    -> throw IllegalArgumentException("Unknown type: $type")
        }
    }
}

// Usage
val n = Notification.create("email", "user@example.com")
n.send("Hello!")
```

> Use the classic inheritance-based approach when creation logic is complex or needs to be overridable by subclasses. Use `companion object` for simple, static creation logic.

---

## Abstract Factory

### Intent

Abstract Factory provides an interface for creating **families of related objects** without specifying their concrete classes. Think of it as a **factory of factories**.

### When to Use

- When the system must be independent of how its products are created
- When you need to enforce consistency among related objects (e.g., all UI components belong to the same theme)
- When you want to swap entire product families easily

### Structure

```
UIFactory                          ← Abstract Factory
    ├── createButton()
    ├── createCheckBox()
    └── createTextField()

LightThemeFactory                  ← Concrete Factory A
DarkThemeFactory                   ← Concrete Factory B

Button, CheckBox, TextField        ← Abstract Products
LightButton, DarkButton, ...       ← Concrete Products

LoginScreen                        ← Client (depends only on abstractions)
```

### Example: UI Theme System

```kotlin
// ─── Abstract Products ─────────────────────────────────────
interface Button {
    fun render()
    fun onClick()
}

interface CheckBox {
    fun render()
    fun toggle()
}

interface TextField {
    fun render()
    fun onInput(text: String)
}

// ─── Concrete Products: Light Theme ────────────────────────
class LightButton : Button {
    override fun render() = println("🔲 Rendering LIGHT button [white bg, dark text]")
    override fun onClick() = println("🔲 LIGHT button clicked")
}

class LightCheckBox : CheckBox {
    override fun render() = println("☑️  Rendering LIGHT checkbox [white bg]")
    override fun toggle() = println("☑️  LIGHT checkbox toggled")
}

class LightTextField : TextField {
    override fun render() = println("📝 Rendering LIGHT text field [white bg]")
    override fun onInput(text: String) = println("📝 LIGHT text field input: \"$text\"")
}

// ─── Concrete Products: Dark Theme ─────────────────────────
class DarkButton : Button {
    override fun render() = println("🔳 Rendering DARK button [dark bg, white text]")
    override fun onClick() = println("🔳 DARK button clicked")
}

class DarkCheckBox : CheckBox {
    override fun render() = println("🔲 Rendering DARK checkbox [dark bg]")
    override fun toggle() = println("🔲 DARK checkbox toggled")
}

class DarkTextField : TextField {
    override fun render() = println("📝 Rendering DARK text field [dark bg]")
    override fun onInput(text: String) = println("📝 DARK text field input: \"$text\"")
}

// ─── Abstract Factory ──────────────────────────────────────
interface UIFactory {
    fun createButton(): Button
    fun createCheckBox(): CheckBox
    fun createTextField(): TextField
}

// ─── Concrete Factories ────────────────────────────────────
class LightThemeFactory : UIFactory {
    override fun createButton()    = LightButton()
    override fun createCheckBox()  = LightCheckBox()
    override fun createTextField() = LightTextField()
}

class DarkThemeFactory : UIFactory {
    override fun createButton()    = DarkButton()
    override fun createCheckBox()  = DarkCheckBox()
    override fun createTextField() = DarkTextField()
}

// ─── Client ────────────────────────────────────────────────
class LoginScreen(private val factory: UIFactory) {

    // Client works only with abstractions, not concrete classes
    private val button    = factory.createButton()
    private val checkBox  = factory.createCheckBox()
    private val textField = factory.createTextField()

    fun render() {
        println("\n=== Rendering Login Screen ===")
        textField.render()
        checkBox.render()
        button.render()
    }

    fun interact() {
        println("\n=== User Interaction ===")
        textField.onInput("john@example.com")
        checkBox.toggle()
        button.onClick()
    }
}

// ─── Entry Point ───────────────────────────────────────────
fun main() {
    val userPrefersDarkMode = true

    // Factory is chosen once — all components stay consistent
    val factory: UIFactory = if (userPrefersDarkMode) DarkThemeFactory() else LightThemeFactory()

    val screen = LoginScreen(factory)
    screen.render()
    screen.interact()
}
```

**Output:**
```
=== Rendering Login Screen ===
📝 Rendering DARK text field [dark bg]
🔲 Rendering DARK checkbox [dark bg]
🔳 Rendering DARK button [dark bg, white text]

=== User Interaction ===
📝 DARK text field input: "john@example.com"
🔲 DARK checkbox toggled
🔳 DARK button clicked
```

---

## Factory Method vs Abstract Factory

| | Factory Method | Abstract Factory |
|---|---|---|
| **Creates** | One product | Family of related products |
| **Mechanism** | Inheritance (subclasses override) | Composition (factory object injected) |
| **Extensibility** | Add a new subclass | Add a new factory + full product set |
| **Use case** | Single object with varying implementation | Multiple objects that must stay consistent |
| **Kotlin idiom** | `companion object` / `abstract fun` | Interface with multiple `create*()` methods |

---

*Part of the **Creational Patterns** series — Kotlin Edition*
