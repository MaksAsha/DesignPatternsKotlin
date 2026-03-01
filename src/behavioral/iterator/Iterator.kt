package behavioral.iterator

// ─── Iterator Interface ────────────────────────────────────
interface Iterator<T> {
    fun hasNext(): Boolean
    fun next(): T
    fun reset()
}

// ─── Aggregate Interface ───────────────────────────────────
interface IterableCollection<T> {
    fun createIterator(): Iterator<T>
    fun createReverseIterator(): Iterator<T>
}

// ─── Element ───────────────────────────────────────────────
data class Track(
    val id: Int,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationSeconds: Int,
    val rating: Int        // 1–5
) {
    val duration: String get() {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        return "%d:%02d".format(m, s)
    }
    override fun toString() = "[$id] \"$title\" — $artist ($duration) ★$rating"
}

// ─── Concrete Collection ───────────────────────────────────
class MusicLibrary : IterableCollection<Track> {

    private val tracks = mutableListOf<Track>()

    fun addTrack(track: Track): MusicLibrary = apply { tracks.add(track) }

    fun size() = tracks.size

    // ── Iterators ──────────────────────────────────────────
    override fun createIterator()        = SequentialIterator(tracks)
    override fun createReverseIterator() = ReverseIterator(tracks)

    fun createShuffleIterator()          = ShuffleIterator(tracks)
    fun createFilterIterator(predicate: (Track) -> Boolean) = FilterIterator(tracks, predicate)
    fun createTopRatedIterator(minRating: Int = 4)          = FilterIterator(tracks) { it.rating >= minRating }
    fun createGenreIterator(genre: String)                  = FilterIterator(tracks) { it.genre.equals(genre, ignoreCase = true) }
}

// ─── Concrete Iterators ────────────────────────────────────

class SequentialIterator(private val tracks: List<Track>) : Iterator<Track> {
    private var index = 0

    override fun hasNext() = index < tracks.size
    override fun next()    = tracks[index++]
    override fun reset()   { index = 0 }
}

class ReverseIterator(private val tracks: List<Track>) : Iterator<Track> {
    private var index = tracks.size - 1

    override fun hasNext() = index >= 0
    override fun next()    = tracks[index--]
    override fun reset()   { index = tracks.size - 1 }
}

class ShuffleIterator(tracks: List<Track>) : Iterator<Track> {
    private val shuffled = tracks.shuffled().toMutableList()
    private var index = 0

    override fun hasNext() = index < shuffled.size
    override fun next()    = shuffled[index++]
    override fun reset()   { index = 0; shuffled.shuffle() }
}

class FilterIterator(
    private val tracks: List<Track>,
    private val predicate: (Track) -> Boolean
) : Iterator<Track> {
    private val filtered = tracks.filter(predicate)
    private var index = 0

    override fun hasNext() = index < filtered.size
    override fun next()    = filtered[index++]
    override fun reset()   { index = 0 }

    fun count() = filtered.size
}

// ─── Music Player — uses iterators without knowing collection internals ──
class MusicPlayer(private val library: MusicLibrary) {

    private var currentIterator: Iterator<Track>? = null

    fun play(iterator: Iterator<Track>) {
        currentIterator = iterator
        println("  ▶ Starting playback (${library.size()} tracks in library)\n")
        while (iterator.hasNext()) {
            val track = iterator.next()
            println("  ♫  Now playing: $track")
        }
        println()
    }

    fun playAll()                  = play(library.createIterator())
    fun playReversed()             = play(library.createReverseIterator())
    fun playShuffle()              = play(library.createShuffleIterator())
    fun playGenre(genre: String)   = play(library.createGenreIterator(genre))
    fun playTopRated(min: Int = 4) = play(library.createTopRatedIterator(min))
}

// ─── Kotlin Extension — bridge to Kotlin's native for-each ─
// Makes our custom Iterator work with Kotlin's for loop
operator fun <T> Iterator<T>.iterator(): kotlin.collections.Iterator<T> =
    object : kotlin.collections.Iterator<T> {
        override fun hasNext() = this@iterator.hasNext()
        override fun next()    = this@iterator.next()
    }

// ─── Client ────────────────────────────────────────────────
fun main() {

    val library = MusicLibrary().apply {
        addTrack(Track(1, "Bohemian Rhapsody",  "Queen",         "A Night at the Opera",  "Rock",      354, 5))
        addTrack(Track(2, "Hotel California",   "Eagles",        "Hotel California",       "Rock",      391, 5))
        addTrack(Track(3, "Stairway to Heaven", "Led Zeppelin",  "Led Zeppelin IV",        "Rock",      482, 5))
        addTrack(Track(4, "Blinding Lights",    "The Weeknd",    "After Hours",            "Pop",       200, 4))
        addTrack(Track(5, "Shape of You",       "Ed Sheeran",    "Divide",                 "Pop",       234, 3))
        addTrack(Track(6, "Take Five",          "Dave Brubeck",  "Time Out",               "Jazz",      324, 5))
        addTrack(Track(7, "So What",            "Miles Davis",   "Kind of Blue",           "Jazz",      565, 4))
        addTrack(Track(8, "Lose Yourself",      "Eminem",        "8 Mile Soundtrack",      "Hip-Hop",   326, 4))
        addTrack(Track(9, "HUMBLE.",            "Kendrick Lamar","DAMN.",                  "Hip-Hop",   177, 4))
    }

    val player = MusicPlayer(library)

    println("════ Sequential ════════════════════════════════")
    player.playAll()

    println("════ Reversed ══════════════════════════════════")
    player.playReversed()

    println("════ Jazz only ═════════════════════════════════")
    player.playGenre("Jazz")

    println("════ Top Rated (★5 only) ════════════════════════")
    player.playTopRated(min = 5)

    println("════ Using iterator in Kotlin for loop ══════════")
    val rockIterator = library.createGenreIterator("Rock")
    for (track in rockIterator) {
        println("  🎸 $track")
    }

    println("\n════ Manual iteration ════════════════════════════")
    val topIterator = library.createTopRatedIterator(4)
    println("  Found ${(topIterator as FilterIterator).count()} tracks rated ★4+\n")
    while (topIterator.hasNext()) {
        println("  ★ ${topIterator.next()}")
    }

    // Reset and iterate again
    println("\n  Resetting iterator...")
    topIterator.reset()
    println("  First track after reset: ${topIterator.next()}")
}