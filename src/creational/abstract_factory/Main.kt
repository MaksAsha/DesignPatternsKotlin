package creational.abstract_factory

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
        textField.onInput("My text input")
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