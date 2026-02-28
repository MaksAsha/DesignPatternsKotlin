package creational.abstract_factory

interface Button {
    fun render()
    fun onClick()
}

interface Checkbox {
    fun render()
    fun toggle()
}

interface TextField {
    fun render()
    fun onInput(text: String)
}

class LightButton: Button {
    override fun render() {
        println("Render Light button")
    }

    override fun onClick() {
        println("Light button clicked")
    }
}

class DarkButton: Button {
    override fun render() {
        println("Dark button clicked")
    }

    override fun onClick() {
        println("Dark button clicked")
    }
}

class LightCheckbox: Checkbox {
    override fun render() {
        println("Light checkbox clicked")
    }

    override fun toggle() {
        println("Light checkbox toggle clicked")
    }
}

class DarkCheckbox: Checkbox {
    override fun render() {
        println("Dark checkbox clicked")
    }

    override fun toggle() {
        println("Dark checkbox toggle toggle clicked")
    }
}

class LightTextField: TextField {
    override fun render() {
        println("Light text field clicked")
    }

    override fun onInput(text: String) {
        println("Light text field input: $text")
    }
}

class DarkTextField: TextField {
    override fun render() {
        println("Dark text field input")
    }

    override fun onInput(text: String) {
        println("Dark text field input: $text")
    }
}


