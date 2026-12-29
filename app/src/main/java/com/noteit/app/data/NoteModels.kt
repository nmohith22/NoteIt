package com.noteit.app.data

import androidx.compose.runtime.Immutable

@Immutable
enum class NoteColor(val key: String, val label: String) {
    DEFAULT("default", "Default"),
    SAND("sand", "Sand"),
    SAGE("sage", "Sage"),
    SKY("sky", "Sky"),
    LAVENDER("lavender", "Lavender"),
    ROSE("rose", "Rose"),
    PEACH("peach", "Peach"),
    SLATE("slate", "Slate");

    companion object {
        fun fromKey(key: String?): NoteColor =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class CheckboxStyle(val key: String, val label: String) {
    CIRCLE("circle", "Circles"),
    SQUARE("square", "Squares"),
    DIAMOND("diamond", "Diamonds"),
    STAR("star", "Stars"),
    HEART("heart", "Hearts"),
    ANIMALS("animals", "Paws");

    companion object {
        fun fromKey(key: String?): CheckboxStyle =
            entries.firstOrNull { it.key == key } ?: CIRCLE
    }
}

enum class NoteTheme(val key: String, val label: String) {
    NONE("none", "Plain"),
    GROCERIES("groceries", "Market"),
    TRAVEL("travel", "Horizon"),
    MUSIC("music", "Rhythm"),
    PLACES("places", "Atlas"),
    CELEBRATION("celebration", "Confetti"),
    COOKING("cooking", "Kitchen");

    companion object {
        fun fromKey(key: String?): NoteTheme =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class AppThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppPalette(val key: String, val label: String) {
    COBALT("cobalt", "Cobalt"),
    VERMILION("vermilion", "Vermilion"),
    EMERALD("emerald", "Emerald"),
    IRIS("iris", "Iris"),
    AMBER("amber", "Amber");

    companion object {
        fun fromKey(key: String?): AppPalette =
            entries.firstOrNull { it.key == key } ?: COBALT
    }
}

enum class NoteSection(val label: String) {
    NOTES("Notes"),
    ARCHIVE("Archive"),
    TRASH("Trash"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    UNCHECKED("Unchecked"),
    CHECKED("Checked"),
    LISTS("Lists"),
    NOTES("Notes"),
    PINNED("Pinned"),
}

enum class MatchLocation {
    TITLE,
    BODY,
    ACTIVE_ITEM,
    CHECKED_ITEM,
}

@Immutable
data class NoteItem(
    val id: Long,
    val noteId: Long,
    val text: String,
    val isChecked: Boolean = false,
    val position: Int = 0,
    val indentLevel: Int = 0,
) {
    companion object {
        const val MAX_INDENT_LEVEL = 3
    }
}

@Immutable
data class Note(
    val id: Long,
    val title: String = "",
    val body: String = "",
    val isChecklist: Boolean = false,
    val color: NoteColor = NoteColor.DEFAULT,
    val theme: NoteTheme = NoteTheme.NONE,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val labels: List<String> = emptyList(),
    val items: List<NoteItem> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val activeItems: List<NoteItem>
        get() = items.filter { !it.isChecked }.sortedBy { it.position }

    val checkedItems: List<NoteItem>
        get() = items.filter { it.isChecked }.sortedBy { it.position }

    val isEmpty: Boolean
        get() = title.isBlank() &&
            if (isChecklist) items.all { it.text.isBlank() } else body.isBlank()

    fun asShareText(): String = buildString {
        if (title.isNotBlank()) appendLine(title)
        if (isChecklist) {
            val active = activeItems.filter { it.text.isNotBlank() }
            val checked = checkedItems.filter { it.text.isNotBlank() }
            active.forEach { appendLine("${"  ".repeat(it.indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL))}☐ ${it.text}") }
            if (checked.isNotEmpty()) {
                if (active.isNotEmpty()) appendLine()
                checked.forEach { appendLine("${"  ".repeat(it.indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL))}☑ ${it.text}") }
            }
        } else {
            append(body)
        }
    }.trim()
}

@Immutable
data class TextRangeMatch(
    val start: Int,
    val endExclusive: Int,
)

@Immutable
data class SearchMatch(
    val noteId: Long,
    val location: MatchLocation,
    val snippet: String,
    val highlightRanges: List<TextRangeMatch>,
    val itemId: Long? = null,
    val bodyCharOffset: Int? = null,
    val bodyLineNumber: Int? = null,
)

@Immutable
data class SearchResult(
    val note: Note,
    val titleRanges: List<TextRangeMatch>,
    val matches: List<SearchMatch>,
    val activeMatchCount: Int,
    val checkedMatchCount: Int,
    val totalMatchCount: Int,
    val score: Int,
)

@Immutable
data class InNoteMatch(
    val id: String,
    val location: MatchLocation,
    val itemId: Long? = null,
    val bodyCharOffset: Int? = null,
    val preview: String,
)
