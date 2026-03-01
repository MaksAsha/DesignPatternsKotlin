package behavioral.chain_of_responsibility

// ─── Request & Response ────────────────────────────────────
data class HttpRequest(
    val method: String,
    val path: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    val attributes: MutableMap<String, Any> = mutableMapOf()  // shared context
)

data class HttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
) {
    override fun toString() = "HTTP $statusCode — $body"
}

// ─── Base Handler ──────────────────────────────────────────
abstract class Middleware {
    private var next: Middleware? = null

    // Fluent API to build the chain
    fun setNext(middleware: Middleware): Middleware {
        next = middleware
        return middleware
    }

    // Subclasses call this to pass to the next handler
    protected fun proceed(request: HttpRequest): HttpResponse {
        return next?.handle(request)
            ?: HttpResponse(500, "No handler could process the request")
    }

    abstract fun handle(request: HttpRequest): HttpResponse
}

// ─── Concrete Handlers ─────────────────────────────────────

// 1. Rate Limiter — blocks too many requests from same IP
class RateLimiterMiddleware(
    private val maxRequests: Int = 5
) : Middleware() {

    private val requestCounts = mutableMapOf<String, Int>()

    override fun handle(request: HttpRequest): HttpResponse {
        val ip = request.headers["X-Forwarded-For"] ?: "unknown"
        val count = requestCounts.merge(ip, 1, Int::plus) ?: 1

        println("  [RateLimit] IP=$ip requests=$count/$maxRequests")

        if (count > maxRequests) {
            return HttpResponse(429, "Too Many Requests — slow down, $ip")
        }

        return proceed(request)
    }
}

// 2. Authentication — validates Bearer token
class AuthMiddleware(
    private val validTokens: Map<String, String>  // token → username
) : Middleware() {

    override fun handle(request: HttpRequest): HttpResponse {
        val authHeader = request.headers["Authorization"]

        if (authHeader == null) {
            println("  [Auth] No Authorization header")
            return HttpResponse(401, "Unauthorized — missing token")
        }

        val token = authHeader.removePrefix("Bearer ").trim()
        val username = validTokens[token]

        if (username == null) {
            println("  [Auth] Invalid token: $token")
            return HttpResponse(401, "Unauthorized — invalid token")
        }

        // Store username in request context for downstream handlers
        request.attributes["username"] = username
        println("  [Auth] Authenticated as '$username'")
        return proceed(request)
    }
}

// 3. Authorization — checks role-based permissions
class AuthorizationMiddleware(
    private val rolePermissions: Map<String, List<String>>  // role → allowed paths
) : Middleware() {

    private val userRoles = mapOf(
        "alice" to "admin",
        "bob"   to "user",
        "carol" to "user"
    )

    override fun handle(request: HttpRequest): HttpResponse {
        val username = request.attributes["username"] as? String
            ?: return HttpResponse(401, "Unauthorized")

        val role = userRoles[username] ?: "guest"
        val allowedPaths = rolePermissions[role] ?: emptyList()
        val isAllowed = allowedPaths.any { request.path.startsWith(it) }

        println("  [Authz] user=$username role=$role path=${request.path} allowed=$isAllowed")

        if (!isAllowed) {
            return HttpResponse(403, "Forbidden — '$username' cannot access '${request.path}'")
        }

        request.attributes["role"] = role
        return proceed(request)
    }
}

// 4. Request Logger — logs all requests that pass previous checks
class LoggingMiddleware : Middleware() {

    override fun handle(request: HttpRequest): HttpResponse {
        val username = request.attributes["username"] ?: "anonymous"
        println("  [Logger] ${request.method} ${request.path} by $username")

        val response = proceed(request)

        println("  [Logger] Response: $response")
        return response
    }
}

// 5. Request Validator — validates body for POST/PUT
class ValidationMiddleware : Middleware() {

    override fun handle(request: HttpRequest): HttpResponse {
        if (request.method in listOf("POST", "PUT")) {
            if (request.body.isNullOrBlank()) {
                println("  [Validator] Empty body rejected for ${request.method}")
                return HttpResponse(400, "Bad Request — body is required for ${request.method}")
            }
            if (request.body.length > 10_000) {
                println("  [Validator] Body too large: ${request.body.length} chars")
                return HttpResponse(413, "Payload Too Large")
            }
            println("  [Validator] Body valid (${request.body.length} chars)")
        }
        return proceed(request)
    }
}

// 6. Router — final handler that actually processes the request
class RouterMiddleware : Middleware() {

    private val routes = mapOf(
        "GET /api/users"         to { _: HttpRequest -> HttpResponse(200, """["alice","bob","carol"]""") },
        "GET /api/users/profile" to { req: HttpRequest ->
            val user = req.attributes["username"]
            HttpResponse(200, """{"user":"$user","role":"${req.attributes["role"]}"}""")
        },
        "POST /api/users"        to { req: HttpRequest -> HttpResponse(201, "User created: ${req.body}") },
        "DELETE /api/users"      to { _: HttpRequest -> HttpResponse(200, "All users deleted") },
        "GET /health"            to { _: HttpRequest -> HttpResponse(200, "OK") }
    )

    override fun handle(request: HttpRequest): HttpResponse {
        val key = "${request.method} ${request.path}"
        val handler = routes[key]

        return if (handler != null) {
            println("  [Router] Matched route: $key")
            handler(request)
        } else {
            HttpResponse(404, "Not Found — no route for $key")
        }
    }
}

// ─── Pipeline Builder ──────────────────────────────────────
fun buildPipeline(): Middleware {
    val rateLimiter  = RateLimiterMiddleware(maxRequests = 5)
    val auth         = AuthMiddleware(mapOf(
        "token-alice" to "alice",
        "token-bob"   to "bob",
        "token-carol" to "carol"
    ))
    val authz = AuthorizationMiddleware(mapOf(
        "admin" to listOf("/api", "/health"),
        "user"  to listOf("/api/users/profile", "/health")
    ))
    val logger    = LoggingMiddleware()
    val validator = ValidationMiddleware()
    val router    = RouterMiddleware()

    // Build the chain — order matters!
    rateLimiter
        .setNext(auth)
        .setNext(authz)
        .setNext(logger)
        .setNext(validator)
        .setNext(router)

    return rateLimiter  // return the first handler
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val pipeline = buildPipeline()

    fun send(label: String, request: HttpRequest) {
        println("\n══ $label")
        val response = pipeline.handle(request)
        println("  ► Result: $response\n")
    }

    // ── Valid requests ─────────────────────────────────────
    send("GET /health (alice)",
        HttpRequest("GET", "/health",
            headers = mapOf("Authorization" to "Bearer token-alice",
                "X-Forwarded-For" to "192.168.1.1")))

    send("GET /api/users (alice/admin)",
        HttpRequest("GET", "/api/users",
            headers = mapOf("Authorization" to "Bearer token-alice",
                "X-Forwarded-For" to "192.168.1.1")))

    send("GET /api/users/profile (bob/user)",
        HttpRequest("GET", "/api/users/profile",
            headers = mapOf("Authorization" to "Bearer token-bob",
                "X-Forwarded-For" to "192.168.1.2")))

    // ── Blocked at different stages ────────────────────────
    send("No token → blocked at Auth",
        HttpRequest("GET", "/api/users",
            headers = mapOf("X-Forwarded-For" to "10.0.0.1")))

    send("Bob → blocked at Authz (no access to /api/users)",
        HttpRequest("GET", "/api/users",
            headers = mapOf("Authorization" to "Bearer token-bob",
                "X-Forwarded-For" to "192.168.1.2")))

    send("POST with empty body → blocked at Validator",
        HttpRequest("POST", "/api/users",
            headers = mapOf("Authorization" to "Bearer token-alice",
                "X-Forwarded-For" to "192.168.1.1"),
            body = null))
}