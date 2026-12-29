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
                itemObj.put("indentLevel", item.indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL))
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
                            indentLevel = itemObj.optInt("indentLevel", 0).coerceIn(0, NoteItem.MAX_INDENT_LEVEL),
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
        val now = System.currentTimeMillis()
        if (clean.isEmpty()) {
            return Note(id = 0L, title = baseTitle(fileName), body = "", isChecklist = false, createdAt = now, updatedAt = now)
        }

        val checklistRegex = Regex("^(\\s*)(?:[-*•]\\s+\\[\\s?[xX]?\\s?]|[☐☑✓✔])\\s*(.+)$")
        val checkedPrefix = Regex("^\\s*(?:[-*•]\\s+\\[[xX]]|[☑✓✔])")
        val mdStrikeRegex = Regex("^(\\s*)(?:[-*•]\\s+)?~~(.+?)~~\\s*$")
        val separatorRegex = Regex("^\\s*(?:[-*_]{3,}|─{3,})\\s*$")

        val allRawLines = clean.lines()
        val nonEmptyLines = allRawLines.filter { it.isNotBlank() && !separatorRegex.matches(it) }

        val hasExplicitChecklist = nonEmptyLines.count { line ->
            checklistRegex.containsMatchIn(line) || mdStrikeRegex.containsMatchIn(line) || line.contains('\u0336')
        }
        if (nonEmptyLines.isNotEmpty() && hasExplicitChecklist * 2 >= nonEmptyLines.size) {
            val items = mutableListOf<NoteItem>()
            var belowSeparator = false
            for (line in allRawLines) {
                if (separatorRegex.matches(line)) {
                    belowSeparator = true
                    continue
                }
                if (line.isBlank()) continue
                val level = computeIndent(line)
                val checkMatch = checklistRegex.find(line)
                val mdMatch = mdStrikeRegex.find(line)
                when {
                    checkMatch != null -> {
                        val cleaned = stripStrikethrough(checkMatch.groupValues[2].trim())
                        if (cleaned.isNotEmpty()) {
                            items.add(
                                NoteItem(
                                    id = 0L,
                                    noteId = 0L,
                                    text = cleaned,
                                    isChecked = belowSeparator || checkedPrefix.containsMatchIn(line) || isStruckThrough(checkMatch.groupValues[2]),
                                    position = items.size,
                                    indentLevel = level,
                                ),
                            )
                        }
                    }
                    mdMatch != null -> {
                        val cleaned = stripStrikethrough(mdMatch.groupValues[2].trim())
                        if (cleaned.isNotEmpty()) {
                            items.add(
                                NoteItem(
                                    id = 0L,
                                    noteId = 0L,
                                    text = cleaned,
                                    isChecked = true,
                                    position = items.size,
                                    indentLevel = level,
                                ),
                            )
                        }
                    }
                    else -> {
                        val struck = isStruckThrough(line)
                        val cleaned = stripStrikethrough(line.trim())
                        if (cleaned.isNotEmpty()) {
                            items.add(
                                NoteItem(
                                    id = 0L,
                                    noteId = 0L,
                                    text = cleaned,
                                    isChecked = belowSeparator || struck,
                                    position = items.size,
                                    indentLevel = level,
                                ),
                            )
                        }
                    }
                }
            }
            return Note(
                id = 0L,
                title = baseTitle(fileName),
                isChecklist = true,
                items = items,
                createdAt = now,
                updatedAt = now,
            )
        }

        val blocks = splitIntoBlocks(allRawLines, separatorRegex)
        val hasTitleBlock = blocks.size >= 2 &&
            blocks[0].lines.size == 1 &&
            blocks[0].lines[0].trim().length in 1..80
        val title = if (hasTitleBlock) blocks[0].lines[0].trim() else baseTitle(fileName)
        val bodyBlocks = if (hasTitleBlock) blocks.drop(1) else blocks
        val totalListLines = bodyBlocks.sumOf { it.lines.size }
        val looksLikeSplitChecklist = (bodyBlocks.size >= 2 && totalListLines >= 4 &&
            bodyBlocks.all { block -> block.lines.all { it.trim().length <= 140 } }) ||
            bodyBlocks.any { it.afterSeparator }

        if (looksLikeSplitChecklist) {
            val items = mutableListOf<NoteItem>()
            bodyBlocks.forEachIndexed { blockIdx, block ->
                val isCheckedBlock = block.afterSeparator || (bodyBlocks.size == 2 && blockIdx == 1)
                block.lines.forEach { rawLine ->
                    val level = computeIndent(rawLine)
                    val struck = isStruckThrough(rawLine)
                    val cleaned = stripStrikethrough(
                        rawLine.replace(Regex("^\\s*(?:[-*•]|\\[\\s?[xX]?\\s?]|[☐☑✓✔])\\s*"), "").trim(),
                    )
                    if (cleaned.isNotEmpty()) {
                        items.add(
                            NoteItem(
                                id = 0L,
                                noteId = 0L,
                                text = cleaned,
                                isChecked = isCheckedBlock || struck,
                                position = items.size,
                                indentLevel = level,
                            ),
                        )
                    }
                }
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
            title = baseTitle(fileName),
            body = clean,
            isChecklist = false,
            createdAt = now,
            updatedAt = now,
        )
    }

    private data class TextBlock(val lines: List<String>, val afterSeparator: Boolean)

    private fun splitIntoBlocks(rawLines: List<String>, separatorRegex: Regex): List<TextBlock> {
        val blocks = mutableListOf<TextBlock>()
        var current = mutableListOf<String>()
        var seenSeparator = false
        var currentAfterSep = false
        for (line in rawLines) {
            if (separatorRegex.matches(line)) {
                if (current.isNotEmpty()) {
                    blocks.add(TextBlock(current, currentAfterSep))
                    current = mutableListOf()
                }
                seenSeparator = true
                currentAfterSep = true
                continue
            }
            if (line.isBlank()) {
                if (current.isNotEmpty()) {
                    blocks.add(TextBlock(current, currentAfterSep))
                    current = mutableListOf()
                    currentAfterSep = seenSeparator
                }
                continue
            }
            current.add(line)
        }
        if (current.isNotEmpty()) {
            blocks.add(TextBlock(current, currentAfterSep))
        }
        return blocks
    }

    private fun computeIndent(line: String): Int {
        val leading = line.takeWhile { it == ' ' || it == '\t' }
        return (leading.replace("\t", "  ").length / 2).coerceIn(0, NoteItem.MAX_INDENT_LEVEL)
    }

    private fun isStruckThrough(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.contains('\u0336') || (trimmed.startsWith("~~") && trimmed.endsWith("~~") && trimmed.length > 4)
    }

    private fun stripStrikethrough(text: String): String =
        text.replace("\u0336", "")
            .replace(Regex("^~~(.*)~~$"), "$1")
            .trim()

    fun parseDocHtml(fileName: String, html: String): Note {
        val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
        val title = decodeHtmlEntities(titleMatch?.groupValues?.get(1)?.trim().orEmpty())
            .ifBlank { baseTitle(fileName) }
        val withoutNoise = html
            .replace(Regex("<head[^>]*>.*?</head>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<(script|style)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<hr[^>]*>", RegexOption.IGNORE_CASE), "\n---\n")

        val struckTagRegex = Regex(
            "<(s|del|strike)[^>]*>(.*?)</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        val styledStrikeRegex = Regex(
            "<(span|p|li|div)[^>]*style=\"[^\"]*line-through[^\"]*\"[^>]*>(.*?)</\\1>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
        val hasStrikeMarkup = struckTagRegex.containsMatchIn(withoutNoise) || styledStrikeRegex.containsMatchIn(withoutNoise)

        val marked = if (hasStrikeMarkup) {
            val step1 = struckTagRegex.replace(withoutNoise) { m -> "~~${m.groupValues[2]}~~" }
            styledStrikeRegex.replace(step1) { m -> "~~${m.groupValues[2]}~~" }
        } else {
            withoutNoise
        }

        val plain = marked
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|li|h[1-6]|tr)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "• ")
            .replace(Regex("<[^>]+>"), "")
        val decoded = decodeHtmlEntities(plain)
            .lines()
            .map { it.trimEnd() }
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

        if (hasStrikeMarkup) {
            val items = mutableListOf<NoteItem>()
            var belowSep = false
            decoded.lines().forEach { line ->
                if (line.trim() == "---") {
                    belowSep = true
                    return@forEach
                }
                if (line.isBlank()) return@forEach
                val struck = line.contains("~~")
                val cleaned = line.replace("~~", "")
                    .replace(Regex("^\\s*•\\s*"), "")
                    .trim()
                if (cleaned.isNotEmpty() && cleaned != title) {
                    items.add(
                        NoteItem(
                            id = 0L,
                            noteId = 0L,
                            text = cleaned,
                            isChecked = belowSep || struck,
                            position = items.size,
                            indentLevel = computeIndent(line),
                        ),
                    )
                }
            }
            if (items.isNotEmpty()) {
                return Note(
                    id = 0L,
                    title = title,
                    isChecklist = true,
                    items = items,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                )
            }
        }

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
