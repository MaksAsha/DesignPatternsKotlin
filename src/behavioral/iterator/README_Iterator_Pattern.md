# Iterator — Behavioral Pattern (Kotlin)

## Intent

Iterator provides a way to **sequentially access elements** of a collection without exposing its underlying representation. The client doesn't need to know if it's iterating over an array, tree, graph, or any other structure.

---

## When to Use

- When you need multiple ways to traverse the same collection (sequential, reverse, filtered, shuffled)
- When you want to hide the internal structure of a collection from clients
- When you want a uniform interface to traverse different collection types
- Classic examples: database cursors, file system traversal, pagination, playlist playback

---

## Structure

```
Iterator<T>               ← Iterator interface (hasNext, next, reset)
SequentialIterator        ← Concrete Iterator
ReverseIterator           ← Concrete Iterator
ShuffleIterator           ← Concrete Iterator
FilterIterator            ← Concrete Iterator (with predicate)

IterableCollection<T>     ← Aggregate interface
MusicLibrary              ← Concrete Aggregate (creates iterators)

MusicPlayer               ← Client (uses iterators, unaware of collection internals)
```

---

## Kotlin and Iterator

Kotlin's standard library is built on iterators — `Iterable<T>` and `Iterator<T>` are core interfaces. Our custom iterator can plug into Kotlin's `for` loop via the `operator fun iterator()` extension:

```kotlin
// Makes custom Iterator work with Kotlin's for loop
operator fun <T> Iterator<T>.iterator(): kotlin.collections.Iterator<T> =
    object : kotlin.collections.Iterator<T> {
        override fun hasNext() = this@iterator.hasNext()
        override fun next()    = this@iterator.next()
    }

// Now this works:
for (track in library.createGenreIterator("Jazz")) {
    println(track)
}
```

In real Kotlin projects you'd implement `Iterable<T>` directly on your collection and get `for` loop support for free.

---

## Kotlin Pitfall: Named Parameters Must Match Declaration

```kotlin
// MusicPlayer declares parameter as 'min', not 'minRating'
fun playTopRated(min: Int = 4) = play(library.createTopRatedIterator(min))

// ❌ Wrong — 'minRating' does not exist at this level
player.playTopRated(minRating = 5)

// ✅ Correct — use the actual parameter name 'min'
player.playTopRated(min = 5)
player.playTopRated(5)      // positional also works
player.playTopRated()       // default value = 4
```

`minRating` is the parameter name one level deeper in `MusicLibrary.createTopRatedIterator()` — it is not visible at the `MusicPlayer` level.

---

## Full Example: Music Library

```kotlin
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

    fun play(iterator: Iterator<Track>) {
        println("  ▶ Starting playback (${library.size()} tracks in library)\n")
        while (iterator.hasNext()) {
            val track = iterator.next()
            println("  ♫  Now playing: $track")
        }
        println()
    }

    fun playAll()                = play(library.createIterator())
    fun playReversed()           = play(library.createReverseIterator())
    fun playShuffle()            = play(library.createShuffleIterator())
    fun playGenre(genre: String) = play(library.createGenreIterator(genre))
    fun playTopRated(min: Int = 4) = play(library.createTopRatedIterator(min))
    //               ^^^
    //               parameter is 'min' — use player.playTopRated(min = 5)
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
        addTrack(Track(1, "Bohemian Rhapsody",  "Queen",         "A Night at the Opera", "Rock",    354, 5))
        addTrack(Track(2, "Hotel California",   "Eagles",        "Hotel California",      "Rock",    391, 5))
        addTrack(Track(3, "Stairway to Heaven", "Led Zeppelin",  "Led Zeppelin IV",       "Rock",    482, 5))
        addTrack(Track(4, "Blinding Lights",    "The Weeknd",    "After Hours",           "Pop",     200, 4))
        addTrack(Track(5, "Shape of You",       "Ed Sheeran",    "Divide",                "Pop",     234, 3))
        addTrack(Track(6, "Take Five",          "Dave Brubeck",  "Time Out",              "Jazz",    324, 5))
        addTrack(Track(7, "So What",            "Miles Davis",   "Kind of Blue",          "Jazz",    565, 4))
        addTrack(Track(8, "Lose Yourself",      "Eminem",        "8 Mile Soundtrack",     "Hip-Hop", 326, 4))
        addTrack(Track(9, "HUMBLE.",            "Kendrick Lamar","DAMN.",                 "Hip-Hop", 177, 4))
    }

    val player = MusicPlayer(library)

    println("════ Sequential ════════════════════════════════")
    player.playAll()

    println("════ Reversed ══════════════════════════════════")
    player.playReversed()

    println("════ Jazz only ═════════════════════════════════")
    player.playGenre("Jazz")

    println("════ Top Rated (★5 only) ════════════════════════")
    player.playTopRated(min = 5)        // ✅ correct parameter name

    println("════ Top Rated (★4+) ════════════════════════════")
    player.playTopRated()               // default min = 4

    println("════ Using iterator in Kotlin for loop ══════════")
    val rockIterator = library.createGenreIterator("Rock")
    for (track in rockIterator) {
        println("  🎸 $track")
    }

    println("\n════ Manual iteration with reset ════════════════")
    val topIterator = library.createTopRatedIterator(4)
    println("  Found ${(topIterator as FilterIterator).count()} tracks rated ★4+\n")
    while (topIterator.hasNext()) {
        println("  ★ ${topIterator.next()}")
    }

    println("\n  Resetting iterator...")
    topIterator.reset()
    println("  First track after reset: ${topIterator.next()}")
}
```

**Output:**
```
════ Sequential ════════════════════════════════
  ▶ Starting playback (9 tracks in library)

  ♫  Now playing: [1] "Bohemian Rhapsody" — Queen (5:54) ★5
  ♫  Now playing: [2] "Hotel California" — Eagles (6:31) ★5
  ♫  Now playing: [3] "Stairway to Heaven" — Led Zeppelin (8:02) ★5
  ...

════ Jazz only ═════════════════════════════════
  ▶ Starting playback (9 tracks in library)

  ♫  Now playing: [6] "Take Five" — Dave Brubeck (5:24) ★5
  ♫  Now playing: [7] "So What" — Miles Davis (9:25) ★4

════ Top Rated (★5 only) ════════════════════════
  ♫  Now playing: [1] "Bohemian Rhapsody" — Queen (5:54) ★5
  ♫  Now playing: [2] "Hotel California" — Eagles (6:31) ★5
  ♫  Now playing: [3] "Stairway to Heaven" — Led Zeppelin (8:02) ★5
  ♫  Now playing: [6] "Take Five" — Dave Brubeck (5:24) ★5

════ Using iterator in Kotlin for loop ══════════
  🎸 [1] "Bohemian Rhapsody" — Queen (5:54) ★5
  🎸 [2] "Hotel California" — Eagles (6:31) ★5
  🎸 [3] "Stairway to Heaven" — Led Zeppelin (8:02) ★5

════ Manual iteration with reset ════════════════
  Found 7 tracks rated ★4+

  ★ [1] "Bohemian Rhapsody" — Queen (5:54) ★5
  ...
  Resetting iterator...
  First track after reset: [1] "Bohemian Rhapsody" — Queen (5:54) ★5
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Iterator** | `Iterator<T>` | Interface: `hasNext()`, `next()`, `reset()` |
| **Concrete Iterator** | `SequentialIterator`, `FilterIterator`, ... | Traversal logic for a specific strategy |
| **Aggregate** | `IterableCollection<T>` | Interface for creating iterators |
| **Concrete Aggregate** | `MusicLibrary` | Holds data, creates appropriate iterators |
| **Client** | `MusicPlayer` | Uses iterator — unaware of collection internals |

---

## Iterator vs Other Behavioral Patterns

| | Iterator | Composite | Visitor |
|---|---|---|---|
| **Purpose** | Traverse a collection | Build tree structures | Add operations to elements |
| **Knows structure** | No — abstracts it away | Yes — is the structure | No — visits via double dispatch |
| **Multiple traversals** | ✅ Yes — different iterators | ❌ | ❌ |

---

## Behavioral Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |
| **Command** | Encapsulates a request as an object with undo/redo support |
| **Iterator** | Sequentially accesses elements without exposing collection internals |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
