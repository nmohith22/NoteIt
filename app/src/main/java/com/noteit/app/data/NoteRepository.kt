package com.noteit.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NoteRepository(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL DEFAULT '',
                body TEXT NOT NULL DEFAULT '',
                is_checklist INTEGER NOT NULL DEFAULT 0,
                color TEXT NOT NULL DEFAULT 'default',
                theme TEXT NOT NULL DEFAULT 'none',
                is_pinned INTEGER NOT NULL DEFAULT 0,
                is_archived INTEGER NOT NULL DEFAULT 0,
                is_trashed INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE note_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                note_id INTEGER NOT NULL,
                text TEXT NOT NULL DEFAULT '',
                is_checked INTEGER NOT NULL DEFAULT 0,
                position INTEGER NOT NULL DEFAULT 0,
                indent_level INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(note_id) REFERENCES notes(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_note_items_note ON note_items(note_id, is_checked, position)")
        db.execSQL(
            """
            CREATE TABLE labels (
                name TEXT PRIMARY KEY
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE note_labels (
                note_id INTEGER NOT NULL,
                label_name TEXT NOT NULL,
                PRIMARY KEY(note_id, label_name),
                FOREIGN KEY(note_id) REFERENCES notes(id) ON DELETE CASCADE,
                FOREIGN KEY(label_name) REFERENCES labels(name) ON DELETE CASCADE
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE notes ADD COLUMN theme TEXT NOT NULL DEFAULT 'none'")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE note_items ADD COLUMN indent_level INTEGER NOT NULL DEFAULT 0")
        }
    }

    suspend fun ensureSeededAndLoad(): Pair<List<Note>, List<String>> = withContext(Dispatchers.IO) {
        val prefs = dbHasAnyNotes()
        if (!prefs) {
            seedStarterNotes()
        }
        loadAllNotes() to loadAllLabels()
    }

    private fun dbHasAnyNotes(): Boolean {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM notes", null).use { c ->
            return c.moveToFirst() && c.getInt(0) > 0
        }
    }

    suspend fun loadAllNotesAsync(): List<Note> = withContext(Dispatchers.IO) { loadAllNotes() }

    suspend fun loadAllLabelsAsync(): List<String> = withContext(Dispatchers.IO) { loadAllLabels() }

    fun loadAllLabels(): List<String> {
        val labels = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT name FROM labels ORDER BY name COLLATE NOCASE", null).use { c ->
            while (c.moveToNext()) labels.add(c.getString(0))
        }
        return labels
    }

    fun loadAllNotes(): List<Note> {
        val db = readableDatabase
        val itemsByNote = HashMap<Long, MutableList<NoteItem>>()
        db.rawQuery(
            "SELECT id, note_id, text, is_checked, position, indent_level FROM note_items ORDER BY note_id, position, id",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val noteId = c.getLong(1)
                itemsByNote.getOrPut(noteId) { mutableListOf() }.add(
                    NoteItem(
                        id = c.getLong(0),
                        noteId = noteId,
                        text = c.getString(2),
                        isChecked = c.getInt(3) == 1,
                        position = c.getInt(4),
                        indentLevel = c.getInt(5).coerceIn(0, NoteItem.MAX_INDENT_LEVEL),
                    ),
                )
            }
        }

        val labelsByNote = HashMap<Long, MutableList<String>>()
        db.rawQuery("SELECT note_id, label_name FROM note_labels ORDER BY label_name COLLATE NOCASE", null).use { c ->
            while (c.moveToNext()) {
                labelsByNote.getOrPut(c.getLong(0)) { mutableListOf() }.add(c.getString(1))
            }
        }

        val notes = mutableListOf<Note>()
        db.rawQuery(
            """
            SELECT id, title, length(body), is_checklist, color, theme, is_pinned, is_archived, is_trashed, created_at, updated_at
            FROM notes
            ORDER BY is_pinned DESC, updated_at DESC, id DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val bodyLen = c.getInt(2)
                val body = if (bodyLen == 0) "" else readBodyChunked(db, id, bodyLen)
                notes.add(
                    Note(
                        id = id,
                        title = c.getString(1),
                        body = body,
                        isChecklist = c.getInt(3) == 1,
                        color = NoteColor.fromKey(c.getString(4)),
                        theme = NoteTheme.fromKey(c.getString(5)),
                        isPinned = c.getInt(6) == 1,
                        isArchived = c.getInt(7) == 1,
                        isTrashed = c.getInt(8) == 1,
                        labels = labelsByNote[id] ?: emptyList(),
                        items = itemsByNote[id] ?: emptyList(),
                        createdAt = c.getLong(9),
                        updatedAt = c.getLong(10),
                    ),
                )
            }
        }
        return notes
    }

    private fun readBodyChunked(db: SQLiteDatabase, noteId: Long, totalChars: Int): String {
        if (totalChars <= BODY_CHUNK_SIZE) {
            db.rawQuery("SELECT body FROM notes WHERE id = ?", arrayOf(noteId.toString())).use { c ->
                return if (c.moveToFirst()) c.getString(0) ?: "" else ""
            }
        }
        val sb = StringBuilder(totalChars)
        var offset = 1
        while (offset <= totalChars) {
            db.rawQuery(
                "SELECT substr(body, ?, ?) FROM notes WHERE id = ?",
                arrayOf(offset.toString(), BODY_CHUNK_SIZE.toString(), noteId.toString()),
            ).use { c ->
                if (c.moveToFirst()) sb.append(c.getString(0) ?: "")
            }
            offset += BODY_CHUNK_SIZE
        }
        return sb.toString()
    }

    suspend fun createNote(
        title: String = "",
        body: String = "",
        isChecklist: Boolean = false,
        color: NoteColor = NoteColor.DEFAULT,
        theme: NoteTheme = NoteTheme.NONE,
        isPinned: Boolean = false,
        labels: List<String> = emptyList(),
        initialItems: List<Pair<String, Boolean>> = emptyList(),
    ): Note = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val db = writableDatabase
        var noteId = -1L
        val insertedItems = mutableListOf<NoteItem>()

        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("title", title)
                put("body", body)
                put("is_checklist", if (isChecklist) 1 else 0)
                put("color", color.key)
                put("theme", theme.key)
                put("is_pinned", if (isPinned) 1 else 0)
                put("is_archived", 0)
                put("is_trashed", 0)
                put("created_at", now)
                put("updated_at", now)
            }
            noteId = db.insertOrThrow("notes", null, cv)

            initialItems.forEachIndexed { idx, (text, checked) ->
                val iv = ContentValues().apply {
                    put("note_id", noteId)
                    put("text", text)
                    put("is_checked", if (checked) 1 else 0)
                    put("position", idx)
                }
                val itemId = db.insertOrThrow("note_items", null, iv)
                insertedItems.add(NoteItem(itemId, noteId, text, checked, idx))
            }

            labels.forEach { raw ->
                val name = raw.trim()
                if (name.isNotEmpty()) {
                    db.insertWithOnConflict("labels", null, ContentValues().apply { put("name", name) }, SQLiteDatabase.CONFLICT_IGNORE)
                    db.insertWithOnConflict(
                        "note_labels",
                        null,
                        ContentValues().apply {
                            put("note_id", noteId)
                            put("label_name", name)
                        },
                        SQLiteDatabase.CONFLICT_IGNORE,
                    )
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        Note(
            id = noteId,
            title = title,
            body = body,
            isChecklist = isChecklist,
            color = color,
            theme = theme,
            isPinned = isPinned,
            labels = labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            items = insertedItems,
            createdAt = now,
            updatedAt = now,
        )
    }

    suspend fun saveNote(note: Note) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("title", note.title)
                put("body", note.body)
                put("is_checklist", if (note.isChecklist) 1 else 0)
                put("color", note.color.key)
                put("theme", note.theme.key)
                put("is_pinned", if (note.isPinned) 1 else 0)
                put("is_archived", if (note.isArchived) 1 else 0)
                put("is_trashed", if (note.isTrashed) 1 else 0)
                put("updated_at", now)
            }
            db.update("notes", cv, "id = ?", arrayOf(note.id.toString()))

            db.delete("note_items", "note_id = ?", arrayOf(note.id.toString()))
            val stmt = db.compileStatement(
                "INSERT INTO note_items(id, note_id, text, is_checked, position, indent_level) VALUES(?, ?, ?, ?, ?, ?)",
            )
            try {
                note.items.forEachIndexed { idx, item ->
                    if (item.id > 0L) {
                        stmt.bindLong(1, item.id)
                    } else {
                        stmt.bindNull(1)
                    }
                    stmt.bindLong(2, note.id)
                    stmt.bindString(3, item.text)
                    stmt.bindLong(4, if (item.isChecked) 1L else 0L)
                    stmt.bindLong(5, idx.toLong())
                    stmt.bindLong(6, item.indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL).toLong())
                    stmt.executeInsert()
                    stmt.clearBindings()
                }
            } finally {
                stmt.close()
            }

            db.delete("note_labels", "note_id = ?", arrayOf(note.id.toString()))
            note.labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { name ->
                db.insertWithOnConflict("labels", null, ContentValues().apply { put("name", name) }, SQLiteDatabase.CONFLICT_IGNORE)
                db.insertWithOnConflict(
                    "note_labels",
                    null,
                    ContentValues().apply {
                        put("note_id", note.id)
                        put("label_name", name)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
            }
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving note ${note.id}", e)
            throw e
        } finally {
            db.endTransaction()
        }
    }

    suspend fun toggleItemChecked(noteId: Long, itemId: Long, checked: Boolean) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val cv = ContentValues().apply { put("is_checked", if (checked) 1 else 0) }
            db.update("note_items", cv, "id = ? AND note_id = ?", arrayOf(itemId.toString(), noteId.toString()))
            db.update("notes", ContentValues().apply { put("updated_at", now) }, "id = ?", arrayOf(noteId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun deleteNoteForever(noteId: Long) = withContext(Dispatchers.IO) {
        writableDatabase.delete("notes", "id = ?", arrayOf(noteId.toString()))
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        writableDatabase.delete("notes", "is_trashed = 1", null)
    }

    suspend fun createLabel(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        writableDatabase.insertWithOnConflict(
            "labels",
            null,
            ContentValues().apply { put("name", clean) },
            SQLiteDatabase.CONFLICT_IGNORE,
        )
    }

    suspend fun deleteLabel(name: String) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("note_labels", "label_name = ?", arrayOf(name))
            db.delete("labels", "name = ?", arrayOf(name))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun restoreLabel(name: String, noteIds: List<Long>) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertWithOnConflict(
                "labels",
                null,
                ContentValues().apply { put("name", clean) },
                SQLiteDatabase.CONFLICT_IGNORE,
            )
            noteIds.forEach { noteId ->
                db.insertWithOnConflict(
                    "note_labels",
                    null,
                    ContentValues().apply {
                        put("note_id", noteId)
                        put("label_name", clean)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun importBatch(batch: ImportBatch): Int = withContext(Dispatchers.IO) {
        val db = writableDatabase
        var imported = 0
        db.beginTransaction()
        try {
            val existingKeys = HashSet<String>()
            db.rawQuery("SELECT title, created_at, is_checklist FROM notes", null).use { c ->
                while (c.moveToNext()) {
                    existingKeys.add("${c.getString(0)}|${c.getLong(1)}|${c.getInt(2)}")
                }
            }
            batch.labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { name ->
                db.insertWithOnConflict(
                    "labels",
                    null,
                    ContentValues().apply { put("name", name) },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
            }
            batch.notes.forEach { note ->
                val flag = if (note.isChecklist) 1 else 0
                val dedupeKey = "${note.title}|${note.createdAt}|$flag"
                if (batch.source != ImportSource.DOCS && dedupeKey in existingKeys) {
                    return@forEach
                }
                existingKeys.add(dedupeKey)
                val cv = ContentValues().apply {
                    put("title", note.title)
                    put("body", note.body)
                    put("is_checklist", flag)
                    put("color", note.color.key)
                    put("theme", note.theme.key)
                    put("is_pinned", if (note.isPinned) 1 else 0)
                    put("is_archived", if (note.isArchived) 1 else 0)
                    put("is_trashed", if (note.isTrashed) 1 else 0)
                    put("created_at", note.createdAt)
                    put("updated_at", note.updatedAt)
                }
                val noteId = db.insertOrThrow("notes", null, cv)
                note.items.sortedBy { it.position }.forEachIndexed { idx, item ->
                    db.insertOrThrow(
                        "note_items",
                        null,
                        ContentValues().apply {
                            put("note_id", noteId)
                            put("text", item.text)
                            put("is_checked", if (item.isChecked) 1 else 0)
                            put("position", idx)
                            put("indent_level", item.indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL))
                        },
                    )
                }
                note.labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { name ->
                    db.insertWithOnConflict(
                        "labels",
                        null,
                        ContentValues().apply { put("name", name) },
                        SQLiteDatabase.CONFLICT_IGNORE,
                    )
                    db.insertWithOnConflict(
                        "note_labels",
                        null,
                        ContentValues().apply {
                            put("note_id", noteId)
                            put("label_name", name)
                        },
                        SQLiteDatabase.CONFLICT_IGNORE,
                    )
                }
                imported++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        imported
    }

    suspend fun nextItemId(): Long = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.rawQuery("SELECT COALESCE(MAX(id), 0) + 1 FROM note_items", null).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 1L
        }
    }

    private suspend fun seedStarterNotes() {
        createLabel("Shopping")
        createLabel("Home")
        createLabel("Travel")
        createLabel("Work")

        val activeGroceries = listOf(
            "Sourdough bread (bakery loaf)",
            "Extra virgin olive oil (cold pressed)",
            "Organic whole milk",
            "Honeycrisp apples (6)",
            "Free-range pasture eggs (18)",
            "Avocados (3 ripe, 2 firm)",
            "Baby spinach (large clamshell)",
            "San Marzano crushed tomatoes (2 cans)",
            "Garlic bulbs (3)",
            "Fresh basil bunch",
            "Parmigiano-Reggiano wedge",
            "Sparkling mineral water (lime)",
            "Roasted salted almonds",
            "Greek yogurt (plain, full fat)",
            "Blueberries (2 pints)",
            "Rolled oats (steel cut fallback)",
            "Ground cinnamon",
            "Lemon (4)",
            "Ginger root",
            "Red onions (2)",
            "Sweet potatoes (4)",
            "Cilantro",
            "Limes (6)",
            "Black beans (canned, low sodium)",
            "Brown jasmine rice",
            "Soy sauce (low sodium)",
            "Sesame oil (toasted)",
            "Salmon fillets (skin-on, 2)",
            "Asparagus bunch",
            "Cherry tomatoes",
            "Feta cheese block",
            "Cucumber (English)",
            "Hummus (garlic)",
            "Dark chocolate 72% bar",
            "Coffee beans (medium roast whole)",
        ).map { it to false }

        val checkedGroceries = listOf(
            "Sea salt flakes (Maldon)",
            "Black peppercorns (refill)",
            "Balsamic vinegar (aged)",
            "White wine vinegar",
            "Dijon mustard",
            "Apple cider vinegar",
            "Maple syrup (Grade A dark)",
            "Raw honey (local)",
            "Peanut butter (crunchy, unsalted)",
            "Almond butter",
            "Tahini paste",
            "Tomato paste tube",
            "Coconut milk (full fat, 3 cans)",
            "Chickpeas (dried 1 lb)",
            "Red lentils",
            "Quinoa (tri-color)",
            "Basmati rice (5 lb bag)",
            "Rigatoni pasta",
            "Spaghetti (bronze die)",
            "Orzo",
            "Bread flour (unbleached)",
            "All-purpose flour",
            "Baking powder",
            "Baking soda",
            "Active dry yeast packets",
            "Vanilla extract (pure)",
            "Cocoa powder (Dutch process)",
            "Brown sugar (dark)",
            "Powdered sugar",
            "Cornstarch",
            "Kosher salt (Diamond Crystal)",
            "Smoked paprika",
            "Ground cumin",
            "Coriander seed",
            "Chili flakes (Calabrian)",
            "Oregano (dried Greek)",
            "Bay leaves",
            "Thyme (dried)",
            "Rosemary",
            "Turmeric",
            "Curry powder",
            "Garam masala",
            "Cardamom pods",
            "Nutmeg (whole)",
            "Cayenne pepper",
            "Garlic powder",
            "Onion powder",
            "Chicken stock (low sodium, 2 boxes)",
            "Vegetable broth",
            "Soy milk (unsweetened)",
            "Oat milk (barista)",
            "Heavy cream",
            "Unsalted butter (2 blocks)",
            "Salted butter (Irish)",
            "Sharp cheddar block",
            "Gruyere wedge",
            "Mozzarella balls",
            "Ricotta",
            "Frozen peas",
            "Frozen edamame",
            "Frozen mango chunks",
            "Frozen berries mix",
            "Frozen corn",
            "Salsa verde",
            "Hot sauce (cholula)",
            "Sriracha",
            "Olive oil cooking spray",
            "Miso paste (white)",
            "Fish sauce",
            "Rice vinegar",
            "Mirin",
            "Capers",
            "Kalamata olives (pitted)",
            "Sun-dried tomatoes",
            "Artichoke hearts (jarred)",
            "Roasted red peppers",
            "Pickled jalapenos",
            "Walnuts (halves)",
            "Pecans",
            "Cashews (raw)",
            "Pumpkin seeds",
            "Chia seeds",
            "Flaxseed meal",
            "Paper towels (6 pack)",
            "Dishwasher pods",
        ).map { it to true }

        createNote(
            title = "Master Grocery & Pantry List",
            isChecklist = true,
            color = NoteColor.SAND,
            theme = NoteTheme.GROCERIES,
            isPinned = true,
            labels = listOf("Shopping", "Home"),
            initialItems = activeGroceries + checkedGroceries,
        )

        createNote(
            title = "Welcome to NoteIt",
            body = "Keep-style notes with two upgrades:\n\n1. Zero limits: add hundreds or thousands of checklist items without ever being asked to delete checked ones.\n\n2. Search inside notes: type \"olive oil\" or \"passport\" in the search bar to see the exact matching items inline, then tap any match to jump straight to it — even if it is tucked inside Checked items.\n\nTip: paste a multi-line list into any checklist item to split it into separate items automatically.",
            isChecklist = false,
            color = NoteColor.SAGE,
            theme = NoteTheme.COOKING,
            isPinned = true,
            labels = emptyList(),
        )

        createNote(
            title = "Weekend Cabin Packing",
            isChecklist = true,
            color = NoteColor.SKY,
            theme = NoteTheme.TRAVEL,
            labels = listOf("Travel"),
            initialItems = listOf(
                "Rain shell jacket" to false,
                "Headlamp + spare AAA batteries" to false,
                "Offline trail maps downloaded" to false,
                "First-aid kit" to false,
                "Pour-over cone & filters" to false,
                "Olive oil travel bottle" to false,
                "Passport & cabin gate code" to true,
                "Wool hiking socks (3 pairs)" to true,
                "USB-C power bank (charged)" to true,
                "Sleeping bag liner" to true,
            ),
        )

        createNote(
            title = "Home Maintenance Log",
            body = "2026-10-12: Replaced HVAC filter (20x25x4 MERV 11). Next due January 2027.\n\n2026-09-04: Cleaned kitchen sink P-trap and oiled butcher block counter with mineral oil.\n\n2026-08-19: Tested smoke and CO detectors on both floors; swapped hallway 9V battery.\n\n2026-06-28: Flushed tankless water heater with white vinegar for 45 minutes.",
            isChecklist = false,
            color = NoteColor.DEFAULT,
            labels = listOf("Home"),
        )

        createNote(
            title = "Q1 Reading & Research Queue",
            isChecklist = true,
            color = NoteColor.LAVENDER,
            labels = listOf("Work"),
            initialItems = listOf(
                "The Design of Everyday Things — Don Norman" to false,
                "Designing Data-Intensive Applications ch. 7–9" to false,
                "Refactoring UI — Spacing & visual hierarchy notes" to false,
                "Laws of UX — Jakob's & Fitts's Law case studies" to true,
                "Material Design 3 adaptive navigation guide" to true,
            ),
        )
    }

    companion object {
        private const val TAG = "NoteRepository"
        private const val DB_NAME = "noteit.db"
        private const val DB_VERSION = 3
        private const val BODY_CHUNK_SIZE = 400_000
    }
}
