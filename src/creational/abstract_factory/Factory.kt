package creational.abstract_factory

// ─── Abstract Factory ──────────────────────────────────────
interface UIFactory {
    fun createButton(): Button
    fun createCheckBox(): Checkbox
    fun createTextField(): TextField
}

// ─── Concrete Factories ────────────────────────────────────
class LightThemeFactory : UIFactory {
    override fun createButton()    = LightButton()
    override fun createCheckBox()  = LightCheckbox()
    override fun createTextField() = LightTextField()
}

class DarkThemeFactory : UIFactory {
    override fun createButton()    = DarkButton()
    override fun createCheckBox()  = DarkCheckbox()
    override fun createTextField() = DarkTextField()
}
