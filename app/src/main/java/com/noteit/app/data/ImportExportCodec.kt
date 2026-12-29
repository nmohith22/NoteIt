package com.noteit.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

enum class ImportSource(val label: String) {
    BACKUP("NoteIt backup"),
    KEEP("Google Keep"),
    DOCS("Google Docs"),
}

data class ImportBatch(
    val source: ImportSource,
    val notes: List<Note>,
    val labels: List<String> = emptyList(),
    val skippedCount: Int = 0,
)

object ImportExportCodec {

    private const val BACKUP_FORMAT = "noteit-backup"
    private const val BACKUP_VERSION = 1

    fun exportBackupJson(notes: List<Note>, labels: List<String>): String {
        val root = JSONObject()
        root.put("format", BACKUP_FORMAT)
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val labelsArray = JSONArray()
        labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { labelsArray.put(it) }
        root.put("labels", labelsArray)

        val notesArray = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject()
            obj.put("id", note.id)
            obj.put("title", note.title)
            obj.put("body", note.body)
            obj.put("isChecklist", note.isChecklist)
            obj.put("color", note.color.key)
            obj.put("theme", note.theme.key)
            obj.put("isPinned", note.isPinned)
            obj.put("isArchived", note.isArchived)
            obj.put("isTrashed", note.isTrashed)
            obj.put("createdAt", note.createdAt)
            obj.put("updatedAt", note.updatedAt)

            val noteLabels = JSONArray()
            note.labels.forEach { noteLabels.put(it) }
            obj.put("labels", noteLabels)

            val itemsArray = JSONArray()
            note.items.sortedBy { it.position }.forEachIndexed { idx, item ->
                val itemObj = JSONObject()
                itemObj.put("text", item.text)
                itemObj.put("isChecked", item.isChecked)
                itemObj.put("position", idx)
                itemsArray.put(itemObj)
            }
            obj.put("items", itemsArray)
            notesArray.put(obj)
        }
        root.put("notes", notesArray)
        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): ImportBatch {
        val clean = rawJson.removePrefix("\uFEFF").trim()
        val root = JSONObject(clean)
        if (root.optString("format") != BACKUP_FORMAT || !root.has("notes")) {
            throw IllegalArgumentException("Not a valid NoteIt backup file")
        }

        val labels = mutableListOf<String>()
        root.optJSONArray("labels")?.let { arr ->
            for (i in 0 until arr.length()) {
                val name = arr.optString(i).trim()
                if (name.isNotEmpty()) labels.add(name)
            }
        }

        val notesArray = root.getJSONArray("notes")
        val notes = mutableListOf<Note>()
        var skipped = 0
        for (i in 0 until notesArray.length()) {
            val obj = notesArray.optJSONObject(i)
            if (obj == null) {
                skipped++
                continue
            }
            val now = System.currentTimeMillis()
            val noteLabels = mutableListOf<String>()
            obj.optJSONArray("labels")?.let { arr ->
                for (j in 0 until arr.length()) {
                    val name = arr.optString(j).trim()
                    if (name.isNotEmpty()) noteLabels.add(name)
                }
            }
            val items = mutableListOf<NoteItem>()
            obj.optJSONArray("items")?.let { arr ->
                for (j in 0 until arr.length()) {
                    val itemObj = arr.optJSONObject(j) ?: continue
                    items.add(
                        NoteItem(
                            id = 0L,
                            noteId = 0L,
                            text = itemObj.optString("text", ""),
                            isChecked = itemObj.optBoolean("isChecked", false),
                            position = itemObj.optInt("position", j),
                        ),
                    )
                }
            }
            notes.add(
                Note(
                    id = 0L,
                    title = obj.optString("title", ""),
                    body = obj.optString("body", ""),
                    isChecklist = obj.optBoolean("isChecklist", false),
                    color = NoteColor.fromKey(obj.optString("color", NoteColor.DEFAULT.key)),
                    theme = NoteTheme.fromKey(obj.optString("theme", NoteTheme.NONE.key)),
                    isPinned = obj.optBoolean("isPinned", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isTrashed = obj.optBoolean("isTrashed", false),
                    labels = noteLabels.distinct(),
                    items = items,
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                ),
            )
        }
        return ImportBatch(
            source = ImportSource.BACKUP,
            notes = notes,
            labels = labels.distinct(),
            skippedCount = skipped,
        )
    }

    fun parseKeepNoteJson(rawJson: String): Note? {
        val clean = rawJson.removePrefix("\uFEFF").trim()
        if (!clean.startsWith("{")) return null
        val obj = JSONObject(clean)
        val hasKeepField = obj.has("textContent") || obj.has("listContent") ||
            obj.has("userEditedTimestampUsec") || obj.has("createdTimestampUsec")
        if (!hasKeepField) return null

        val now = System.currentTimeMillis()
        val createdAt = obj.optLong("createdTimestampUsec", 0L).let { if (it > 0L) it / 1000L else now }
        val updatedAt = obj.optLong("userEditedTimestampUsec", 0L).let { if (it > 0L) it / 1000L else createdAt }
        val labels = mutableListOf<String>()
        obj.optJSONArray("labels")?.let { arr ->
            for (i in 0 until arr.length()) {
                val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                if (name.isNotEmpty()) labels.add(name)
            }
        }

        val listArray = obj.optJSONArray("listContent")
        val isChecklist = listArray != null && listArray.length() > 0
        val items = if (isChecklist) {
            buildList {
                for (i in 0 until listArray.length()) {
                    val row = listArray.optJSONObject(i) ?: continue
                    add(
                        NoteItem(
                            id = 0L,
                            noteId = 0L,
                            text = row.optString("text", ""),
                            isChecked = row.optBoolean("isChecked", false),
                            position = i,
                        ),
                    )
                }
            }
        } else {
            emptyList()
        }

        val body = if (isChecklist) "" else obj.optString("textContent", "")
        val title = obj.optString("title", "")
        if (title.isBlank() && body.isBlank() && items.all { it.text.isBlank() }) return null

        return Note(
            id = 0L,
            title = title,
            body = body,
            isChecklist = isChecklist,
            color = mapKeepColor(obj.optString("color", "DEFAULT")),
            isPinned = obj.optBoolean("isPinned", false),
            isArchived = obj.optBoolean("isArchived", false),
            isTrashed = obj.optBoolean("isTrashed", false),
            labels = labels.distinct(),
            items = items,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    fun parseKeepTakeoutZip(inputStream: InputStream): ImportBatch {
        val notes = mutableListOf<Note>()
        val labels = mutableSetOf<String>()
        var skipped = 0
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".json", ignoreCase = true)) {
                    val content = zis.readBytes().toString(StandardCharsets.UTF_8)
                    val parsed = try {
                        parseKeepNoteJson(content)
                    } catch (_: Exception) {
                        null
                    }
                    if (parsed != null) {
                        notes.add(parsed)
                        labels.addAll(parsed.labels)
                    } else {
                        skipped++
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return ImportBatch(
            source = ImportSource.KEEP,
            notes = notes,
            labels = labels.toList(),
            skippedCount = skipped,
        )
    }

    fun parseDocText(fileName: String, content: String): Note {
        val clean = content.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n").trim()
        val title = baseTitle(fileName)
        val lines = clean.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val checklistRegex = Regex("^(?:[-*•]\\s+\\[\\s?[xX]?\\s?]|[☐☑✓✔])\\s*(.+)$")
        val checkedPrefix = Regex("^(?:[-*•]\\s+\\[[xX]]|[☑✓✔])")
        val checklistMatches = lines.mapNotNull { line -> checklistRegex.find(line)?.let { line to it.groupValues[1].trim() } }

        val now = System.currentTimeMillis()
        if (lines.isNotEmpty() && checklistMatches.size * 2 >= lines.size) {
            val items = checklistMatches.mapIndexed { idx, (raw, text) ->
                NoteItem(
                    id = 0L,
                    noteId = 0L,
                    text = text,
                    isChecked = checkedPrefix.containsMatchIn(raw),
                    position = idx,
                )
            }
            return Note(
                id = 0L,
                title = title,
                isChecklist = true,
                items = items,
                createdAt = now,
                updatedAt = now,
            )
        }
        return Note(
            id = 0L,
            title = title,
            body = clean,
            isChecklist = false,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun parseDocHtml(fileName: String, html: String): Note {
        val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
        val title = decodeHtmlEntities(titleMatch?.groupValues?.get(1)?.trim().orEmpty())
            .ifBlank { baseTitle(fileName) }
        val withoutNoise = html
            .replace(Regex("<head[^>]*>.*?</head>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<(script|style)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|li|h[1-6]|tr)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "• ")
            .replace(Regex("<[^>]+>"), "")
        val decoded = decodeHtmlEntities(withoutNoise)
            .lines()
            .map { it.trimEnd() }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
        val now = System.currentTimeMillis()
        return Note(
            id = 0L,
            title = title,
            body = decoded,
            isChecklist = false,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun parseDocx(fileName: String, inputStream: InputStream): Note {
        var documentXml: String? = null
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    documentXml = zis.readBytes().toString(StandardCharsets.UTF_8)
                    break
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val xml = documentXml ?: throw IllegalArgumentException("Missing word/document.xml in DOCX")
        val paragraphs = Regex("<w:p[\\s>].*?</w:p>", RegexOption.DOT_MATCHES_ALL).findAll(xml)
        val lines = paragraphs.map { p ->
            Regex("<w:t[^>]*>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL)
                .findAll(p.value)
                .joinToString("") { decodeHtmlEntities(it.groupValues[1]) }
                .trim()
        }.filter { it.isNotEmpty() }.toList()

        val now = System.currentTimeMillis()
        return Note(
            id = 0L,
            title = baseTitle(fileName),
            body = lines.joinToString("\n"),
            isChecklist = false,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun importFromBytes(fileName: String, bytes: ByteArray): ImportBatch {
        val lower = fileName.lowercase()
        val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

        if (lower.endsWith(".docx")) {
            return ImportBatch(
                source = ImportSource.DOCS,
                notes = listOf(parseDocx(fileName, ByteArrayInputStream(bytes))),
            )
        }
        if (lower.endsWith(".zip") || isZip) {
            val hasDocxXml = containsZipEntry(bytes, "word/document.xml")
            return if (hasDocxXml) {
                ImportBatch(
                    source = ImportSource.DOCS,
                    notes = listOf(parseDocx(fileName, ByteArrayInputStream(bytes))),
                )
            } else {
                parseKeepTakeoutZip(ByteArrayInputStream(bytes))
            }
        }

        val text = bytes.toString(StandardCharsets.UTF_8)
        val trimmed = text.removePrefix("\uFEFF").trim()
        if (lower.endsWith(".json") || trimmed.startsWith("{")) {
            val asBackup = try {
                parseBackupJson(trimmed)
            } catch (_: Exception) {
                null
            }
            if (asBackup != null) return asBackup

            val keepNote = parseKeepNoteJson(trimmed)
                ?: throw IllegalArgumentException("Unrecognized JSON format")
            return ImportBatch(
                source = ImportSource.KEEP,
                notes = listOf(keepNote),
                labels = keepNote.labels,
            )
        }
        if (lower.endsWith(".html") || lower.endsWith(".htm") || trimmed.startsWith("<!doctype", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)) {
            return ImportBatch(
                source = ImportSource.DOCS,
                notes = listOf(parseDocHtml(fileName, text)),
            )
        }
        return ImportBatch(
            source = ImportSource.DOCS,
            notes = listOf(parseDocText(fileName, text)),
        )
    }

    private fun containsZipEntry(bytes: ByteArray, target: String): Boolean {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals(target, ignoreCase = true)) return true
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return false
    }

    private fun baseTitle(fileName: String): String =
        fileName.substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .replace('_', ' ')
            .trim()
            .ifBlank { "Imported note" }

    private fun decodeHtmlEntities(input: String): String =
        input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace(Regex("&#(\\d+);")) { match ->
                match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
            }
            .replace(Regex("&#x([0-9a-fA-F]+);")) { match ->
                match.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: match.value
            }

    private fun mapKeepColor(keepColor: String): NoteColor = when (keepColor.uppercase()) {
        "YELLOW", "SAND" -> NoteColor.SAND
        "GREEN", "TEAL", "SAGE" -> NoteColor.SAGE
        "BLUE", "CERULEAN", "SKY" -> NoteColor.SKY
        "PURPLE", "LAVENDER" -> NoteColor.LAVENDER
        "PINK", "RED", "ROSE" -> NoteColor.ROSE
        "ORANGE", "PEACH" -> NoteColor.PEACH
        "GRAY", "BROWN", "SLATE" -> NoteColor.SLATE
        else -> NoteColor.DEFAULT
    }
}
