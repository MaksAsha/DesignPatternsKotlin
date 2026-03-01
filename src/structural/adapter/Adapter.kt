package structural.adapter

// ─── Target Interface ──────────────────────────────────────
// This is what our application expects to work with
interface PaymentProcessor {
    fun processPayment(amount: Double, currency: String): PaymentResult
    fun refund(transactionId: String, amount: Double): PaymentResult
    fun getTransactionStatus(transactionId: String): String
}

data class PaymentResult(
    val success: Boolean,
    val transactionId: String,
    val message: String
)

// ─── Incompatible 3rd Party SDKs ──────────────────────────
// These are external classes we cannot modify

// Stripe SDK — uses cents, returns maps
class StripeSDK {
    fun charge(amountInCents: Int, curr: String): Map<String, Any> {
        println("  [Stripe] Charging $amountInCents cents in $curr")
        return mapOf("id" to "stripe_txn_001", "status" to "succeeded", "error" to "")
    }

    fun createRefund(chargeId: String, amountInCents: Int): Map<String, Any> {
        println("  [Stripe] Refunding $amountInCents cents for charge $chargeId")
        return mapOf("id" to "stripe_ref_001", "status" to "succeeded", "error" to "")
    }

    fun retrieveCharge(chargeId: String): Map<String, Any> {
        println("  [Stripe] Retrieving charge $chargeId")
        return mapOf("id" to chargeId, "status" to "succeeded")
    }
}

// PayPal SDK — uses strings for amounts, different method names
class PayPalSDK {
    fun executePayment(amount: String, currencyCode: String): PayPalResponse {
        println("  [PayPal] Executing payment of $amount $currencyCode")
        return PayPalResponse(id = "paypal_txn_001", state = "approved", errorMessage = null)
    }

    fun issueRefund(paymentId: String, amount: String): PayPalResponse {
        println("  [PayPal] Issuing refund of $amount for payment $paymentId")
        return PayPalResponse(id = "paypal_ref_001", state = "completed", errorMessage = null)
    }

    fun getPaymentDetails(paymentId: String): PayPalResponse {
        println("  [PayPal] Getting details for payment $paymentId")
        return PayPalResponse(id = paymentId, state = "approved", errorMessage = null)
    }
}

data class PayPalResponse(
    val id: String,
    val state: String,
    val errorMessage: String?
)

// CryptoGate SDK — async style with callbacks, uses satoshis
class CryptoGateSDK {
    fun sendTransaction(satoshis: Long, walletAddress: String, onComplete: (String, Boolean) -> Unit) {
        println("  [CryptoGate] Sending $satoshis satoshis to $walletAddress")
        onComplete("crypto_txn_001", true)
    }

    fun reverseTransaction(txHash: String, onComplete: (String, Boolean) -> Unit) {
        println("  [CryptoGate] Reversing transaction $txHash")
        onComplete("crypto_ref_001", true)
    }

    fun queryTransaction(txHash: String): Pair<String, String> {
        println("  [CryptoGate] Querying transaction $txHash")
        return Pair(txHash, "confirmed")
    }
}

// ─── Adapters ──────────────────────────────────────────────

class StripeAdapter(private val stripe: StripeSDK) : PaymentProcessor {

    override fun processPayment(amount: Double, currency: String): PaymentResult {
        // Adapt: Double dollars → Int cents
        val cents = (amount * 100).toInt()
        val response = stripe.charge(cents, currency)

        return PaymentResult(
            success       = response["status"] == "succeeded",
            transactionId = response["id"] as String,
            message       = if (response["error"] == "") "Payment successful" else response["error"] as String
        )
    }

    override fun refund(transactionId: String, amount: Double): PaymentResult {
        val cents = (amount * 100).toInt()
        val response = stripe.createRefund(transactionId, cents)

        return PaymentResult(
            success       = response["status"] == "succeeded",
            transactionId = response["id"] as String,
            message       = if (response["error"] == "") "Refund successful" else response["error"] as String
        )
    }

    override fun getTransactionStatus(transactionId: String): String {
        val response = stripe.retrieveCharge(transactionId)
        return response["status"] as String
    }
}

class PayPalAdapter(private val paypal: PayPalSDK) : PaymentProcessor {

    override fun processPayment(amount: Double, currency: String): PaymentResult {
        // Adapt: Double → String
        val response = paypal.executePayment(amount.toString(), currency)

        return PaymentResult(
            success       = response.state == "approved",
            transactionId = response.id,
            message       = response.errorMessage ?: "Payment successful"
        )
    }

    override fun refund(transactionId: String, amount: Double): PaymentResult {
        val response = paypal.issueRefund(transactionId, amount.toString())

        return PaymentResult(
            success       = response.state == "completed",
            transactionId = response.id,
            message       = response.errorMessage ?: "Refund successful"
        )
    }

    override fun getTransactionStatus(transactionId: String): String {
        val response = paypal.getPaymentDetails(transactionId)
        // Adapt: PayPal "state" → unified status string
        return when (response.state) {
            "approved"  -> "succeeded"
            "pending"   -> "processing"
            "cancelled" -> "failed"
            else        -> response.state
        }
    }
}

class CryptoGateAdapter(private val crypto: CryptoGateSDK) : PaymentProcessor {

    private val BITCOIN_WALLET = "bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh"
    private val SATOSHIS_PER_USD = 1500L

    override fun processPayment(amount: Double, currency: String): PaymentResult {
        // Adapt: async callback → synchronous result
        // Adapt: USD → satoshis
        var result = PaymentResult(false, "", "")
        val satoshis = (amount * SATOSHIS_PER_USD).toLong()

        crypto.sendTransaction(satoshis, BITCOIN_WALLET) { txId, success ->
            result = PaymentResult(
                success       = success,
                transactionId = txId,
                message       = if (success) "Crypto payment confirmed" else "Transaction failed"
            )
        }
        return result
    }

    override fun refund(transactionId: String, amount: Double): PaymentResult {
        var result = PaymentResult(false, "", "")

        crypto.reverseTransaction(transactionId) { refundId, success ->
            result = PaymentResult(
                success       = success,
                transactionId = refundId,
                message       = if (success) "Crypto refund confirmed" else "Reversal failed"
            )
        }
        return result
    }

    override fun getTransactionStatus(transactionId: String): String {
        val (_, status) = crypto.queryTransaction(transactionId)
        // Adapt: CryptoGate status → unified status string
        return when (status) {
            "confirmed" -> "succeeded"
            "pending"   -> "processing"
            "failed"    -> "failed"
            else        -> status
        }
    }
}

// ─── Client ────────────────────────────────────────────────
// Client only knows about PaymentProcessor — completely unaware of SDKs
class OrderService(private val paymentProcessor: PaymentProcessor) {

    fun placeOrder(orderId: String, amount: Double, currency: String) {
        println("\n>>> Processing order $orderId ($amount $currency)")
        val result = paymentProcessor.processPayment(amount, currency)

        if (result.success) {
            println("✅ Order confirmed — txn: ${result.transactionId}")
        } else {
            println("❌ Order failed — ${result.message}")
        }
    }

    fun cancelOrder(orderId: String, transactionId: String, amount: Double) {
        println("\n>>> Cancelling order $orderId")
        val result = paymentProcessor.refund(transactionId, amount)

        if (result.success) {
            println("✅ Refund issued — txn: ${result.transactionId}")
        } else {
            println("❌ Refund failed — ${result.message}")
        }
    }
}

fun main() {

    println("════ Stripe ════════════════════════════════")
    val stripeService = OrderService(StripeAdapter(StripeSDK()))
    stripeService.placeOrder("ORD-001", 99.99, "USD")
    stripeService.cancelOrder("ORD-001", "stripe_txn_001", 99.99)

    println("\n════ PayPal ════════════════════════════════")
    val paypalService = OrderService(PayPalAdapter(PayPalSDK()))
    paypalService.placeOrder("ORD-002", 149.00, "EUR")

    println("\n════ CryptoGate ════════════════════════════")
    val cryptoService = OrderService(CryptoGateAdapter(CryptoGateSDK()))
    cryptoService.placeOrder("ORD-003", 50.00, "BTC")
}