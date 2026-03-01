package structural.proxy

// ─── Subject Interface ─────────────────────────────────────
interface VideoService {
    fun getVideo(id: String): Video
    fun listVideos(category: String): List<Video>
    fun uploadVideo(video: Video): Boolean
    fun deleteVideo(id: String): Boolean
}

data class Video(
    val id: String,
    val title: String,
    val category: String,
    val sizeMb: Int,
    val content: String = "[video data]"
)

data class User(
    val name: String,
    val role: String,      // "guest", "user", "admin"
    val isPremium: Boolean = false
)

// ─── Real Subject ──────────────────────────────────────────
class RealVideoService : VideoService {

    private val database = mutableMapOf(
        "v001" to Video("v001", "Kotlin Coroutines",   "programming", 250),
        "v002" to Video("v002", "Design Patterns",     "programming", 180),
        "v003" to Video("v003", "Cooking Masterclass", "cooking",     320),
        "v004" to Video("v004", "4K Nature Premium",   "nature",      900)
    )

    override fun getVideo(id: String): Video {
        println("  [DB] Fetching video $id from database...")
        Thread.sleep(100)  // simulate DB latency
        return database[id] ?: throw IllegalArgumentException("Video $id not found")
    }

    override fun listVideos(category: String): List<Video> {
        println("  [DB] Querying videos by category '$category'...")
        Thread.sleep(80)
        return database.values.filter { it.category == category }
    }

    override fun uploadVideo(video: Video): Boolean {
        println("  [DB] Uploading video '${video.title}'...")
        database[video.id] = video
        return true
    }

    override fun deleteVideo(id: String): Boolean {
        println("  [DB] Deleting video $id...")
        return database.remove(id) != null
    }
}

// ─── Proxy 1: Protection Proxy ─────────────────────────────
// Controls access based on user role and permissions
class ProtectionProxy(
    private val realService: VideoService,
    private val currentUser: User
) : VideoService {

    override fun getVideo(id: String): Video {
        // Premium content requires premium account
        val video = realService.getVideo(id)
        if (video.title.contains("Premium") && !currentUser.isPremium) {
            throw SecurityException("❌ '${video.title}' requires a Premium subscription")
        }
        return video
    }

    override fun listVideos(category: String): List<Video> =
        realService.listVideos(category)

    override fun uploadVideo(video: Video): Boolean {
        // Only admins and users can upload
        if (currentUser.role == "guest") {
            throw SecurityException("❌ Guests cannot upload videos")
        }
        println("  [Protection] Upload authorized for '${currentUser.name}'")
        return realService.uploadVideo(video)
    }

    override fun deleteVideo(id: String): Boolean {
        // Only admins can delete
        if (currentUser.role != "admin") {
            throw SecurityException("❌ Only admins can delete videos")
        }
        println("  [Protection] Delete authorized for admin '${currentUser.name}'")
        return realService.deleteVideo(id)
    }
}

// ─── Proxy 2: Caching Proxy ────────────────────────────────
// Caches results to avoid redundant DB calls
class CachingProxy(
    private val realService: VideoService
) : VideoService {

    private val videoCache = mutableMapOf<String, Video>()
    private val categoryCache = mutableMapOf<String, List<Video>>()
    var cacheHits = 0
        private set

    override fun getVideo(id: String): Video {
        return videoCache.getOrPut(id) {
            println("  [Cache] MISS for video $id — fetching from DB")
            realService.getVideo(id)
        }.also { cached ->
            if (videoCache.containsKey(id)) {
                cacheHits++
                println("  [Cache] HIT for video $id — returning cached '${cached.title}'")
            }
        }
    }

    override fun listVideos(category: String): List<Video> {
        return categoryCache.getOrPut(category) {
            println("  [Cache] MISS for category '$category' — fetching from DB")
            realService.listVideos(category)
        }.also {
            if (categoryCache.containsKey(category)) {
                cacheHits++
                println("  [Cache] HIT for category '$category' — ${it.size} videos")
            }
        }
    }

    override fun uploadVideo(video: Video): Boolean {
        // Invalidate cache on write
        videoCache.remove(video.id)
        categoryCache.remove(video.category)
        println("  [Cache] Invalidated cache for '${video.category}'")
        return realService.uploadVideo(video)
    }

    override fun deleteVideo(id: String): Boolean {
        val video = videoCache.remove(id)
        video?.let { categoryCache.remove(it.category) }
        return realService.deleteVideo(id)
    }

    fun printStats() = println("  [Cache] Total hits: $cacheHits | Cached videos: ${videoCache.size}")
}

// ─── Proxy 3: Logging Proxy ────────────────────────────────
// Transparently logs all operations without modifying real service
class LoggingProxy(
    private val realService: VideoService
) : VideoService {

    private val log = mutableListOf<String>()

    private fun <T> logged(operation: String, block: () -> T): T {
        val start = System.currentTimeMillis()
        val entry = "[${java.time.LocalTime.now()}] $operation"
        return try {
            val result = block()
            val duration = System.currentTimeMillis() - start
            log.add("$entry → OK (${duration}ms)")
            result
        } catch (e: Exception) {
            log.add("$entry → ERROR: ${e.message}")
            throw e
        }
    }

    override fun getVideo(id: String)                = logged("GET video[$id]")      { realService.getVideo(id) }
    override fun listVideos(category: String)        = logged("LIST [$category]")    { realService.listVideos(category) }
    override fun uploadVideo(video: Video)           = logged("UPLOAD [${video.id}]"){ realService.uploadVideo(video) }
    override fun deleteVideo(id: String)             = logged("DELETE video[$id]")   { realService.deleteVideo(id) }

    fun printLog() {
        println("\n  === Operation Log ===")
        log.forEach { println("  $it") }
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {

    println("════ Protection Proxy ══════════════════════════")

    val adminUser  = User("Alice", role = "admin",  isPremium = true)
    val guestUser  = User("Bob",   role = "guest",  isPremium = false)
    val regularUser = User("Carol", role = "user",  isPremium = false)

    val adminService = ProtectionProxy(RealVideoService(), adminUser)
    val guestService = ProtectionProxy(RealVideoService(), guestUser)

    // Admin can do everything
    println("\n→ Admin uploading:")
    adminService.uploadVideo(Video("v005", "New Tutorial", "programming", 200))

    println("\n→ Admin deleting:")
    adminService.deleteVideo("v005")

    // Guest is blocked
    println("\n→ Guest trying to upload:")
    try {
        guestService.uploadVideo(Video("v006", "Guest Video", "misc", 100))
    } catch (e: SecurityException) { println(e.message) }

    println("\n→ Regular user trying to access premium content:")
    val regularService = ProtectionProxy(RealVideoService(), regularUser)
    try {
        regularService.getVideo("v004")
    } catch (e: SecurityException) { println(e.message) }

    println("\n════ Caching Proxy ════════════════════════════")

    val cachingService = CachingProxy(RealVideoService())

    println("\n→ First request (cache miss):")
    cachingService.getVideo("v001")

    println("\n→ Second request (cache hit):")
    cachingService.getVideo("v001")

    println("\n→ Third request (cache hit):")
    cachingService.getVideo("v001")

    cachingService.printStats()

    println("\n════ Logging Proxy ════════════════════════════")

    val loggingService = LoggingProxy(RealVideoService())

    loggingService.getVideo("v001")
    loggingService.getVideo("v002")
    loggingService.listVideos("programming")
    loggingService.uploadVideo(Video("v007", "New Video", "programming", 150))

    loggingService.printLog()
}