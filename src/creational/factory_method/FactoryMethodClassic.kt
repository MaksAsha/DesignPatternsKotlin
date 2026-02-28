package creational.factory_method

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
    // Это и есть Factory Method
    abstract fun createNotification(): Notification

    // Общая бизнес-логика использует фабричный метод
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
