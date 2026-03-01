# Command — Behavioral Pattern (Kotlin)

## Intent

Command **encapsulates a request as an object**, letting you parameterize clients with different requests, queue or log requests, and support undoable operations. The invoker doesn't know what operation it's executing or who executes it.

---

## When to Use

- When you need **undo/redo** functionality
- When you want to **queue, schedule, or log** operations
- When you want to implement **macro commands** (transactions)
- When you need to **decouple** the invoker from the receiver
- Classic examples: text editors, GUI actions, database transactions, task schedulers

---

## Structure

```
Command                   ← Command interface (execute + undo)
InsertCommand             ← Concrete Command
DeleteCommand             ← Concrete Command
ReplaceCommand            ← Concrete Command
CopyCommand               ← Concrete Command
PasteCommand              ← Concrete Command
MacroCommand              ← Composite Command (wraps many commands)

TextEditor                ← Receiver (actual logic lives here)
CommandHistory            ← Invoker (executes, tracks undo/redo stacks)
```

---

## The Key Insight: Saved State for Undo

The behavioral.command captures everything it needs to reverse itself **at execution time**:

```kotlin
class DeleteCommand(...) : Command {
    private var deletedText: String = ""  // saved DURING execute

    override fun execute() {
        deletedText = editor.deleteText(position, length)  // capture what was deleted
    }

    override fun undo() {
        editor.insertText(position, deletedText)  // restore it
    }
}
```

---

## Full Example: Text Editor with Undo/Redo

```kotlin
import java.util.ArrayDeque

// ─── Command Interface ─────────────────────────────────────
interface Command {
    fun execute()
    fun undo()
    val description: String
}

// ─── Receiver — the actual editor state ───────────────────
class TextEditor {
    private val content = StringBuilder()
    var cursorPosition: Int = 0
    var clipboard: String = ""

    fun getText() = content.toString()

    fun insertText(position: Int, text: String) {
        content.insert(position, text)
        cursorPosition = position + text.length
    }

    fun deleteText(position: Int, length: Int): String {
        val deleted = content.substring(position, position + length)
        content.delete(position, position + length)
        cursorPosition = position
        return deleted
    }

    fun replaceText(position: Int, length: Int, newText: String): String {
        val old = content.substring(position, position + length)
        content.replace(position, position + length, newText)
        cursorPosition = position + newText.length
        return old
    }

    fun getSelection(start: Int, end: Int) = content.substring(start, end)

    fun print() = println("  📄 \"${content}\" | cursor=$cursorPosition")
}

// ─── Concrete Commands ─────────────────────────────────────

class InsertCommand(
    private val editor: TextEditor,
    private val position: Int,
    private val text: String
) : Command {
    override val description = "Insert \"$text\" at $position"

    override fun execute() {
        editor.insertText(position, text)
    }

    override fun undo() {
        editor.deleteText(position, text.length)
    }
}

class DeleteCommand(
    private val editor: TextEditor,
    private val position: Int,
    private val length: Int
) : Command {
    private var deletedText: String = ""  // saved for undo
    override val description = "Delete $length chars at $position"

    override fun execute() {
        deletedText = editor.deleteText(position, length)
    }

    override fun undo() {
        editor.insertText(position, deletedText)
    }
}

class ReplaceCommand(
    private val editor: TextEditor,
    private val position: Int,
    private val length: Int,
    private val newText: String
) : Command {
    private var oldText: String = ""  // saved for undo
    override val description = "Replace $length chars at $position with \"$newText\""

    override fun execute() {
        oldText = editor.replaceText(position, length, newText)
    }

    override fun undo() {
        editor.replaceText(position, newText.length, oldText)
    }
}

class CopyCommand(
    private val editor: TextEditor,
    private val start: Int,
    private val end: Int
) : Command {
    private var previousClipboard: String = ""
    override val description = "Copy [$start..$end] to clipboard"

    override fun execute() {
        previousClipboard = editor.clipboard
        editor.clipboard = editor.getSelection(start, end)
        println("  📋 Clipboard: \"${editor.clipboard}\"")
    }

    override fun undo() {
        editor.clipboard = previousClipboard
    }
}

class PasteCommand(
    private val editor: TextEditor,
    private val position: Int
) : Command {
    private var actualPasted: String = ""
    override val description = "Paste at $position"

    override fun execute() {
        actualPasted = editor.clipboard
        editor.insertText(position, actualPasted)
    }

    override fun undo() {
        editor.deleteText(position, actualPasted.length)
    }
}

// ─── Macro Command — composite behavioral.command ────────────────────
// Executes multiple commands as one atomic operation
class MacroCommand(
    private val commands: List<Command>,
    override val description: String
) : Command {
    override fun execute() = commands.forEach { it.execute() }
    override fun undo()    = commands.reversed().forEach { it.undo() }
}

// ─── Invoker — Command History with Undo/Redo ─────────────
class CommandHistory {
    private val undoStack = ArrayDeque<Command>()
    private val redoStack = ArrayDeque<Command>()

    fun execute(behavioral.command: Command) {
        println("  ► Execute: ${behavioral.command.description}")
        behavioral.command.execute()
        undoStack.push(behavioral.command)
        redoStack.clear()  // new action clears redo history
    }

    fun undo() {
        if (undoStack.isEmpty()) {
            println("  ✗ Nothing to undo")
            return
        }
        val behavioral.command = undoStack.pop()
        println("  ◄ Undo: ${behavioral.command.description}")
        behavioral.command.undo()
        redoStack.push(behavioral.command)
    }

    fun redo() {
        if (redoStack.isEmpty()) {
            println("  ✗ Nothing to redo")
            return
        }
        val behavioral.command = redoStack.pop()
        println("  ► Redo: ${behavioral.command.description}")
        behavioral.command.execute()
        undoStack.push(behavioral.command)
    }

    fun printHistory() {
        println("  📜 Undo stack (${undoStack.size}): ${undoStack.map { it.description }}")
        println("  📜 Redo stack (${redoStack.size}): ${redoStack.map { it.description }}")
    }
}

// ─── Client ────────────────────────────────────────────────
fun main() {
    val editor  = TextEditor()
    val history = CommandHistory()

    println("════ Basic Editing ═════════════════════════════")

    history.execute(InsertCommand(editor, 0, "Hello"))
    editor.print()

    history.execute(InsertCommand(editor, 5, " World"))
    editor.print()

    history.execute(InsertCommand(editor, 11, "!"))
    editor.print()

    println("\n════ Undo / Redo ═══════════════════════════════")

    history.undo()
    editor.print()

    history.undo()
    editor.print()

    history.redo()
    editor.print()

    println("\n════ Replace & Delete ══════════════════════════")

    history.execute(ReplaceCommand(editor, 6, 5, "Kotlin"))
    editor.print()

    history.execute(DeleteCommand(editor, 0, 6))
    editor.print()

    history.undo()
    editor.print()

    println("\n════ Copy & Paste ══════════════════════════════")

    val freshEditor  = TextEditor()
    val freshHistory = CommandHistory()

    freshHistory.execute(InsertCommand(freshEditor, 0, "Hello Kotlin"))
    freshEditor.print()

    freshHistory.execute(CopyCommand(freshEditor, 6, 12))
    freshHistory.execute(InsertCommand(freshEditor, 12, " — "))
    freshHistory.execute(PasteCommand(freshEditor, 15))
    freshEditor.print()

    println("\n════ Macro Command ═════════════════════════════")

    val macroEditor  = TextEditor()
    val macroHistory = CommandHistory()

    // Format a title: insert text + surround with === ===
    val formatTitle = MacroCommand(
        commands = listOf(
            InsertCommand(macroEditor, 0, "Design Patterns"),
            InsertCommand(macroEditor, 0, "=== "),
            InsertCommand(macroEditor, 19, " ===")
        ),
        description = "Format as title"
    )

    macroHistory.execute(formatTitle)
    macroEditor.print()

    macroHistory.undo()  // undoes all 3 commands atomically
    macroEditor.print()

    println("\n════ History ═══════════════════════════════════")
    history.printHistory()
}
```

**Output:**
```
════ Basic Editing ═════════════════════════════
  ► Execute: Insert "Hello" at 0
  📄 "Hello" | cursor=5
  ► Execute: Insert " World" at 5
  📄 "Hello World" | cursor=11
  ► Execute: Insert "!" at 11
  📄 "Hello World!" | cursor=12

════ Undo / Redo ═══════════════════════════════
  ◄ Undo: Insert "!" at 11
  📄 "Hello World" | cursor=11
  ◄ Undo: Insert " World" at 5
  📄 "Hello" | cursor=5
  ► Redo: Insert " World" at 5
  📄 "Hello World" | cursor=11

════ Replace & Delete ══════════════════════════
  ► Execute: Replace 5 chars at 6 with "Kotlin"
  📄 "Hello Kotlin" | cursor=12
  ► Execute: Delete 6 chars at 0
  📄 "Kotlin" | cursor=0
  ◄ Undo: Delete 6 chars at 0
  📄 "Hello Kotlin" | cursor=6

════ Copy & Paste ══════════════════════════════
  ► Execute: Insert "Hello Kotlin" at 0
  📄 "Hello Kotlin" | cursor=12
  📋 Clipboard: "Kotlin"
  ► Execute: Insert " — " at 12
  ► Execute: Paste at 15
  📄 "Hello Kotlin — Kotlin" | cursor=21

════ Macro Command ═════════════════════════════
  ► Execute: Format as title
  📄 "=== Design Patterns ===" | cursor=23
  ◄ Undo: Format as title
  📄 "" | cursor=0
```

---

## Key Roles

| Role | Class | Responsibility |
|---|---|---|
| **Command** | `Command` | Interface with `execute()` and `undo()` |
| **Concrete Command** | `InsertCommand`, `DeleteCommand`, ... | Binds action to receiver, stores state for undo |
| **Composite Command** | `MacroCommand` | Groups commands into one atomic operation |
| **Receiver** | `TextEditor` | Contains the actual business logic |
| **Invoker** | `CommandHistory` | Triggers commands, manages undo/redo stacks |
| **Client** | `main()` | Creates commands and passes them to the invoker |

---

## Command vs Other Behavioral Patterns

| | Command | Chain of Responsibility | Strategy |
|---|---|---|---|
| **Request** | Encapsulated as object | Passed along a chain | Algorithm selected at runtime |
| **Undo support** | ✅ Built-in | ❌ | ❌ |
| **Queuing** | ✅ Easy | ❌ | ❌ |
| **Receiver** | Decoupled from invoker | Handler decides | Context delegates to strategy |

---

## Behavioral Patterns — Overview So Far

| Pattern | Intent |
|---|---|
| **Chain of Responsibility** | Passes request along a chain until a handler processes it |
| **Command** | Encapsulates a request as an object with undo/redo support |

---

*Part of the **Behavioral Patterns** series — Kotlin Edition*
