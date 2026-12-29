package com.noteit.app.data

object SearchEngine {

    fun tokenize(query: String): List<String> =
        query.trim()
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .distinct()

    fun findHighlightRanges(
        text: String,
        query: String,
        requireAllTokens: Boolean = false,
    ): List<TextRangeMatch> {
        val tokens = tokenize(query)
        if (tokens.isEmpty() || text.isEmpty()) return emptyList()
        if (requireAllTokens && !containsAllTokens(text, tokens)) return emptyList()
        val lower = text.lowercase()
        val raw = mutableListOf<TextRangeMatch>()

        val phrase = query.trim().lowercase()
        if (phrase.isNotEmpty()) {
            var idx = lower.indexOf(phrase)
            while (idx >= 0) {
                raw.add(TextRangeMatch(idx, idx + phrase.length))
                idx = lower.indexOf(phrase, idx + phrase.length)
            }
        }
        for (token in tokens) {
            var idx = lower.indexOf(token)
            while (idx >= 0) {
                raw.add(TextRangeMatch(idx, idx + token.length))
                idx = lower.indexOf(token, idx + token.length)
            }
        }
        return mergeRanges(raw)
    }

    private fun mergeRanges(ranges: List<TextRangeMatch>): List<TextRangeMatch> {
        if (ranges.size <= 1) return ranges
        val sorted = ranges.sortedWith(compareBy({ it.start }, { -it.endExclusive }))
        val merged = mutableListOf(sorted.first())
        for (i in 1 until sorted.size) {
            val prev = merged.last()
            val cur = sorted[i]
            if (cur.start <= prev.endExclusive) {
                merged[merged.lastIndex] = TextRangeMatch(prev.start, maxOf(prev.endExclusive, cur.endExclusive))
            } else {
                merged.add(cur)
            }
        }
        return merged
    }

    private fun containsAllTokens(text: String, tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return false
        val lower = text.lowercase()
        return tokens.all { lower.contains(it) }
    }

    fun buildSnippet(text: String, query: String, maxChars: Int = 110): Pair<String, List<TextRangeMatch>> {
        val normalized = text.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val ranges = findHighlightRanges(normalized, query)
        if (normalized.length <= maxChars || ranges.isEmpty()) {
            val clipped = if (normalized.length > maxChars) normalized.take(maxChars - 1) + "…" else normalized
            val validRanges = ranges.filter { it.start < clipped.length }
                .map { TextRangeMatch(it.start, minOf(it.endExclusive, clipped.length)) }
            return clipped to validRanges
        }

        val first = ranges.first()
        val contextBefore = (maxChars - (first.endExclusive - first.start)).coerceAtLeast(16) / 3
        val start = (first.start - contextBefore).coerceAtLeast(0)
        val end = (start + maxChars).coerceAtMost(normalized.length)
        val adjustedStart = if (end == normalized.length) (end - maxChars).coerceAtLeast(0) else start

        val prefix = if (adjustedStart > 0) "…" else ""
        val suffix = if (end < normalized.length) "…" else ""
        val slice = normalized.substring(adjustedStart, end)
        val result = prefix + slice + suffix
        val shift = prefix.length - adjustedStart

        val shifted = ranges.mapNotNull { r ->
            val s = maxOf(r.start, adjustedStart) + shift
            val e = minOf(r.endExclusive, end) + shift
            if (e > s && s >= prefix.length && e <= result.length - suffix.length) {
                TextRangeMatch(s, e)
            } else {
                null
            }
        }
        return result to shifted
    }

    fun searchNotes(
        notes: List<Note>,
        query: String,
        filter: SearchFilter = SearchFilter.ALL,
        includeArchived: Boolean = false,
        includeTrashed: Boolean = false,
    ): List<SearchResult> {
        val trimmed = query.trim()
        val tokens = tokenize(trimmed)
        if (tokens.isEmpty()) return emptyList()

        return notes.mapNotNull { note ->
            if (note.isTrashed && !includeTrashed) return@mapNotNull null
            if (note.isArchived && !includeArchived && !note.isTrashed) return@mapNotNull null
            when (filter) {
                SearchFilter.LISTS -> if (!note.isChecklist) return@mapNotNull null
                SearchFilter.NOTES -> if (note.isChecklist) return@mapNotNull null
                SearchFilter.PINNED -> if (!note.isPinned) return@mapNotNull null
                else -> Unit
            }

            val titleMatches = containsAllTokens(note.title, tokens)
            val titleRanges = if (titleMatches) findHighlightRanges(note.title, trimmed) else emptyList()
            val labelMatches = note.labels.any { containsAllTokens(it, tokens) }

            val matches = mutableListOf<SearchMatch>()
            var activeCount = 0
            var checkedCount = 0

            if (note.isChecklist) {
                for (item in note.activeItems) {
                    if (containsAllTokens(item.text, tokens)) {
                        activeCount++
                        val (snippet, ranges) = buildSnippet(item.text, trimmed)
                        matches.add(
                            SearchMatch(
                                noteId = note.id,
                                location = MatchLocation.ACTIVE_ITEM,
                                snippet = snippet,
                                highlightRanges = ranges,
                                itemId = item.id,
                            ),
                        )
                    }
                }
                for (item in note.checkedItems) {
                    if (containsAllTokens(item.text, tokens)) {
                        checkedCount++
                        val (snippet, ranges) = buildSnippet(item.text, trimmed)
                        matches.add(
                            SearchMatch(
                                noteId = note.id,
                                location = MatchLocation.CHECKED_ITEM,
                                snippet = snippet,
                                highlightRanges = ranges,
                                itemId = item.id,
                            ),
                        )
                    }
                }
            } else {
                var offset = 0
                note.body.split('\n').forEachIndexed { lineIdx, line ->
                    if (line.isNotBlank() && containsAllTokens(line, tokens)) {
                        activeCount++
                        val (snippet, ranges) = buildSnippet(line, trimmed)
                        matches.add(
                            SearchMatch(
                                noteId = note.id,
                                location = MatchLocation.BODY,
                                snippet = snippet,
                                highlightRanges = ranges,
                                bodyCharOffset = offset,
                                bodyLineNumber = lineIdx + 1,
                            ),
                        )
                    }
                    offset += line.length + 1
                }
            }

            val filteredMatches = when (filter) {
                SearchFilter.UNCHECKED -> matches.filter { it.location != MatchLocation.CHECKED_ITEM }
                SearchFilter.CHECKED -> matches.filter { it.location == MatchLocation.CHECKED_ITEM }
                else -> matches
            }

            val hasQualifyingMatch = when (filter) {
                SearchFilter.CHECKED -> checkedCount > 0
                SearchFilter.UNCHECKED -> activeCount > 0 || (titleMatches && !note.isChecklist)
                else -> titleMatches || labelMatches || filteredMatches.isNotEmpty()
            }
            if (!hasQualifyingMatch) return@mapNotNull null

            val totalCount = (if (titleMatches) 1 else 0) + matches.size
            val score = (if (titleMatches) 100 else 0) +
                (if (note.isPinned) 15 else 0) +
                (activeCount * 10) +
                (checkedCount * 3) +
                (if (labelMatches) 8 else 0)

            SearchResult(
                note = note,
                titleRanges = titleRanges,
                matches = filteredMatches,
                activeMatchCount = activeCount,
                checkedMatchCount = checkedCount,
                totalMatchCount = totalCount,
                score = score,
            )
        }.sortedWith(compareByDescending<SearchResult> { it.score }.thenByDescending { it.note.updatedAt })
    }

    fun findInNoteMatches(note: Note, query: String): List<InNoteMatch> {
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()
        val results = mutableListOf<InNoteMatch>()

        if (containsAllTokens(note.title, tokens)) {
            results.add(
                InNoteMatch(
                    id = "title",
                    location = MatchLocation.TITLE,
                    preview = note.title,
                ),
            )
        }

        if (note.isChecklist) {
            note.activeItems.forEach { item ->
                if (containsAllTokens(item.text, tokens)) {
                    results.add(
                        InNoteMatch(
                            id = "item-${item.id}",
                            location = MatchLocation.ACTIVE_ITEM,
                            itemId = item.id,
                            preview = item.text,
                        ),
                    )
                }
            }
            note.checkedItems.forEach { item ->
                if (containsAllTokens(item.text, tokens)) {
                    results.add(
                        InNoteMatch(
                            id = "item-${item.id}",
                            location = MatchLocation.CHECKED_ITEM,
                            itemId = item.id,
                            preview = item.text,
                        ),
                    )
                }
            }
        } else {
            val lowerBody = note.body.lowercase()
            val primary = query.trim().lowercase()
            if (primary.isNotEmpty()) {
                var idx = lowerBody.indexOf(primary)
                while (idx >= 0) {
                    val lineStart = note.body.lastIndexOf('\n', idx).let { if (it < 0) 0 else it + 1 }
                    val lineEnd = note.body.indexOf('\n', idx).let { if (it < 0) note.body.length else it }
                    val line = note.body.substring(lineStart, lineEnd).trim()
                    results.add(
                        InNoteMatch(
                            id = "body-$idx",
                            location = MatchLocation.BODY,
                            bodyCharOffset = idx,
                            preview = line.ifBlank { primary },
                        ),
                    )
                    idx = lowerBody.indexOf(primary, idx + primary.length)
                }
            }
        }
        return results
    }

    fun parsePastedLines(raw: String): List<String> {
        val prefixRegex = Regex("^\\s*(?:[-*•]|\\[\\s?[xX]?\\s?]|[☐☑✓✔]|\\d+[.)])\\s+")
        return raw.lines()
            .map { it.replace(prefixRegex, "").trim() }
            .filter { it.isNotEmpty() }
    }
}
