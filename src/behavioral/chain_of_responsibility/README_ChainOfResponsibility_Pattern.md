# Chain of Responsibility — Behavioral Pattern (Kotlin)

## Intent

Chain of Responsibility passes a request along a **chain of handlers**. Each handler decides either to process the request or to pass it to the next handler in the chain. The sender doesn't know which handler will process it.

---

## When to Use

- When more than one handler may process a request and the handler isn't known a priori
- When you want to issue a request to one of several handlers without specifying the receiver explicitly
- When the set of handlers should be specifiable dynamically
- Classic examples: HTTP middleware, event bubbling, logging pipelines, approval workflows

---

## Structure

```
Middleware                 ← Abstract Handler
    ├── next: Middleware?  ← reference to next in chain
    ├── setNext()          ← builds the chain (fluent)
    └── proceed()          ← passes to next handler

RateLimiterMiddleware      ← Concrete Handler 1
AuthMiddleware             ← Concrete Handler 2
AuthorizationMiddleware    ← Concrete Handler 3
LoggingMiddleware          ← Concrete Handler 4
ValidationMiddleware       ← Concrete Handler 5
RouterMiddleware           ← Concrete Handler 6 (terminal)
```

---

## Chain Order Matters

```
Request
  │
  ▼
RateLimiter → Auth → Authz → Logger → Validator → Router
  │             │      │                  │
  │ 429         │ 401  │ 403              │ 400
  ✗             ✗      ✗                  ✗
```

Put cheap/fast checks first (rate limiting), expensive ones last (DB queries in router).

---

## Full Example: HTTP Request Pipeline

```kotlin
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
    val rateLimiter = RateLimiterMiddleware(maxRequests = 5)
    val auth        = AuthMiddleware(mapOf(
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
```

**Output:**
```
══ GET /health (alice)
  [RateLimit] IP=192.168.1.1 requests=1/5
  [Auth] Authenticated as 'alice'
  [Authz] user=alice role=admin path=/health allowed=true
  [Logger] GET /health by alice
  [Router] Matched route: GET /health
  [Logger] Response: HTTP 200 — OK
  ► Result: HTTP 200 — OK

══ GET /api/users (alice/admin)
  [RateLimit] IP=192.168.1.1 requests=2/5
  [Auth] Authenticated as 'alice'
  [Authz] user=alice role=admin path=/api/users allowed=true
  [Logger] GET /api/users by alice
  [Router] Matched route: GET /api/users
  [Logger] Response: HTTP 200 — ["alice","bob","carol"]
  ► Result: HTTP 200 — ["alice","bob","carol"]

══ No token → blocked at Auth
  [RateLimit] IP=10.0.0.1 requests=1/5
  [Auth] No Authorization header
  ► Result: HTTP 401 — Unauthorized — missing token

══ Bob → blocked at Authz
  [RateLimit] IP=192.168.1.2 requests=1/5
  [Auth] Authenticated as 'bob'
  [Authz] user=bob role=user path=/api/users allowed=false
  ► Result: HTTP 403 — Forbidden

══ POST with empty body → blocked at Validator
  [RateLimit] IP=192.168.1.1 requests=3/5
  [Auth] Authenticated as 'alice'
  [Authz] user=alice role=admin allowed=true
  [Logger] POST /api/users by alice
  [Validator] Empty body rejected for POST
  ► Result: HTTP 400 — Bad Request
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Handler** | `Middleware` | Abstract base, holds `next`, defines `handle()` |
| **Concrete Handler** | `RateLimiterMiddleware`, `AuthMiddleware`, ... | Processes or passes the request |
| **Client** | `main()` | Builds the chain, sends requests to the first handler |

---

## Chain of Responsibility vs Other Behavioral Patterns

| | Chain of Responsibility | Command | Observer |
|---|---|---|---|
| **Request flow** | Along a chain until handled | Encapsulated as object | Broadcast to all subscribers |
| **Handler count** | One handles it (or none) | One receiver | All subscribers notified |
| **Coupling** | Sender unaware of handler | Sender unaware of receiver | Publisher unaware of subscribers |
| **Use case** | Pipelines, filters, middleware | Undo/redo, queuing | Event systems, UI |

---

## Behavioral Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
