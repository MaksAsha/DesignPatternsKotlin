package behavioral.command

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
    private val pastedText get() = editor.clipboard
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

    fun execute(command: Command) {
        println("  ► Execute: ${command.description}")
        command.execute()
        undoStack.push(command)
        redoStack.clear()  // new action clears redo history
    }

    fun undo() {
        if (undoStack.isEmpty()) {
            println("  ✗ Nothing to undo")
            return
        }
        val command = undoStack.pop()
        println("  ◄ Undo: ${command.description}")
        command.undo()
        redoStack.push(command)
    }

    fun redo() {
        if (redoStack.isEmpty()) {
            println("  ✗ Nothing to redo")
            return
        }
        val command = redoStack.pop()
        println("  ► Redo: ${command.description}")
        command.execute()
        undoStack.push(command)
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

    val text = "Hello Kotlin"
    val freshEditor  = TextEditor()
    val freshHistory = CommandHistory()

    freshHistory.execute(InsertCommand(freshEditor, 0, text))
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