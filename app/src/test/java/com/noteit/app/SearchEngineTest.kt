package com.noteit.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    @Test
    fun findsMatchInside2500ItemChecklistIncludingChecked() {
        val items = (1..2500).map { idx ->
            NoteItem(
                id = idx.toLong(),
                noteId = 1L,
                text = when (idx) {
                    12 -> "Organic olive oil"
                    2437 -> "Cold-pressed extra virgin olive oil (checked)"
                    else -> "Pantry staple #$idx"
                },
                isChecked = idx > 1000,
                position = idx,
            )
        }
        val hugeNote = Note(
            id = 1L,
            title = "Giant Pantry List",
            isChecklist = true,
            items = items,
        )

        val allResults = SearchEngine.searchNotes(listOf(hugeNote), "olive oil")
        assertEquals(1, allResults.size)
        assertEquals(1, allResults[0].activeMatchCount)
        assertEquals(1, allResults[0].checkedMatchCount)
        assertEquals(2, allResults[0].matches.size)
        assertEquals(2437L, allResults[0].matches[1].itemId)
        assertEquals(MatchLocation.CHECKED_ITEM, allResults[0].matches[1].location)

        val checkedOnly = SearchEngine.searchNotes(listOf(hugeNote), "olive oil", SearchFilter.CHECKED)
        assertEquals(1, checkedOnly.size)
        assertEquals(1, checkedOnly[0].matches.size)
        assertEquals(2437L, checkedOnly[0].matches[0].itemId)

        val activeOnly = SearchEngine.searchNotes(listOf(hugeNote), "olive oil", SearchFilter.UNCHECKED)
        assertEquals(1, activeOnly.size)
        assertEquals(1, activeOnly[0].matches.size)
        assertEquals(12L, activeOnly[0].matches[0].itemId)
    }

    @Test
    fun centersSnippetOnLongProseNoteWithValidHighlightOffsets() {
        val prefix = "filler words ".repeat(1500)
        val body = "${prefix}find the golden passport key inside this archive${prefix}"
        val note = Note(id = 2L, title = "Huge Log", body = body, isChecklist = false)

        val results = SearchEngine.searchNotes(listOf(note), "golden passport")
        assertEquals(1, results.size)
        val match = results[0].matches.first()
        assertTrue(match.snippet.contains("golden passport", ignoreCase = true))
        assertTrue(match.highlightRanges.isNotEmpty())
        val first = match.highlightRanges.first()
        assertEquals(
            "golden passport",
            match.snippet.substring(first.start, first.endExclusive).lowercase(),
        )
    }

    @Test
    fun highlightsRegexMetacharactersLiterally() {
        val text = "Price is ($12.50) [sale] + tax"
        val ranges = SearchEngine.findHighlightRanges(text, "($12.50)")
        assertEquals(1, ranges.size)
        assertEquals("($12.50)", text.substring(ranges[0].start, ranges[0].endExclusive))
    }

    @Test
    fun inNoteMatchesOrderActiveBeforeChecked() {
        val note = Note(
            id = 3L,
            title = "Coffee Notes",
            isChecklist = true,
            items = listOf(
                NoteItem(10, 3, "Medium roast coffee", isChecked = true, position = 0),
                NoteItem(11, 3, "Coffee filters #4", isChecked = false, position = 1),
            ),
        )
        val matches = SearchEngine.findInNoteMatches(note, "coffee")
        assertEquals(3, matches.size)
        assertEquals(MatchLocation.TITLE, matches[0].location)
        assertEquals(MatchLocation.ACTIVE_ITEM, matches[1].location)
        assertEquals(11L, matches[1].itemId)
        assertEquals(MatchLocation.CHECKED_ITEM, matches[2].location)
        assertEquals(10L, matches[2].itemId)
    }

    @Test
    fun doesNotHighlightPartialTokenMatchWhenAllTokensRequired() {
        val ranges = SearchEngine.findHighlightRanges(
            text = "Kalamata olives (pitted)",
            query = "olive oil",
            requireAllTokens = true,
        )
        assertTrue(ranges.isEmpty())

        val valid = SearchEngine.findHighlightRanges(
            text = "Olive oil cooking spray",
            query = "olive oil",
            requireAllTokens = true,
        )
        assertEquals(1, valid.size)
        assertEquals("Olive oil", "Olive oil cooking spray".substring(valid[0].start, valid[0].endExclusive))
    }

    @Test
    fun parsesPastedMultiLineChecklistStrippingBullets() {
        val raw = """
            - Apples
            * Oranges
            • Bananas
            [ ] Milk
            [x] Eggs
            1. Bread
            2) Butter
            
              Cheese  
        """.trimIndent()
        assertEquals(
            listOf("Apples", "Oranges", "Bananas", "Milk", "Eggs", "Bread", "Butter", "Cheese"),
            SearchEngine.parsePastedLines(raw),
        )
    }
}
