package com.noteit.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ImportExportTest {

    @Test
    fun backupRoundTripPreservesUnlimitedChecklistAndMetadata() {
        val items = (0 until 500).map { i ->
            NoteItem(
                id = i.toLong(),
                noteId = 1L,
                text = "Item $i",
                isChecked = i % 2 == 0,
                position = i,
                indentLevel = i % 4,
            )
        }
        val source = listOf(
            Note(
                id = 1L,
                title = "Giant Backup Test",
                isChecklist = true,
                color = NoteColor.SKY,
                theme = NoteTheme.TRAVEL,
                isPinned = true,
                isArchived = false,
                isTrashed = false,
                labels = listOf("Travel", "Long"),
                items = items,
                createdAt = 1700000000000L,
                updatedAt = 1700000005000L,
            ),
        )
        val json = ImportExportCodec.exportBackupJson(source, listOf("Travel", "Long"))
        val restored = ImportExportCodec.parseBackupJson(json)
        assertEquals(ImportSource.BACKUP, restored.source)
        assertEquals(1, restored.notes.size)
        assertEquals(listOf("Travel", "Long"), restored.labels)
        assertEquals(500, restored.notes[0].items.size)
        assertEquals(NoteColor.SKY, restored.notes[0].color)
        assertEquals(NoteTheme.TRAVEL, restored.notes[0].theme)
        assertTrue(restored.notes[0].isPinned)
        assertTrue(restored.notes[0].items[0].isChecked)
        assertEquals("Item 499", restored.notes[0].items[499].text)
        assertEquals(0, restored.notes[0].items[0].indentLevel)
        assertEquals(1, restored.notes[0].items[1].indentLevel)
        assertEquals(2, restored.notes[0].items[2].indentLevel)
        assertEquals(3, restored.notes[0].items[3].indentLevel)
        assertTrue(restored.notes[0].asShareText().contains("      ☐ Item 3"))
    }

    @Test
    fun importsGoogleKeepTakeoutZipWithChecklistLabelsAndColors() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("Takeout/Keep/Groceries.json"))
            zos.write(
                """
                {
                  "title": "Keep Groceries",
                  "color": "YELLOW",
                  "isPinned": true,
                  "labels": [{"name": "Shopping"}],
                  "listContent": [
                    {"text": "Olive oil", "isChecked": false},
                    {"text": "Sea salt", "isChecked": true}
                  ],
                  "createdTimestampUsec": 1700000000000000,
                  "userEditedTimestampUsec": 1700000010000000
                }
                """.trimIndent().toByteArray(StandardCharsets.UTF_8),
            )
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("Takeout/Keep/Notes.html"))
            zos.write("<html><body>skip me</body></html>".toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }
        val batch = ImportExportCodec.importFromBytes("takeout-keep.zip", baos.toByteArray())
        assertEquals(ImportSource.KEEP, batch.source)
        assertEquals(1, batch.notes.size)
        val note = batch.notes[0]
        assertEquals("Keep Groceries", note.title)
        assertEquals(NoteColor.SAND, note.color)
        assertTrue(note.isChecklist)
        assertTrue(note.isPinned)
        assertEquals(listOf("Shopping"), note.labels)
        assertEquals(2, note.items.size)
        assertTrue(note.items[1].isChecked)
    }

    @Test
    fun importsGoogleDocsMarkdownChecklistHtmlAndDocx() {
        val mdBatch = ImportExportCodec.importFromBytes(
            "Packing_List.md",
            "- [ ] Jacket\n  - [x] Passport\n    - [ ] Headlamp".toByteArray(StandardCharsets.UTF_8),
        )
        assertEquals(ImportSource.DOCS, mdBatch.source)
        assertTrue(mdBatch.notes[0].isChecklist)
        assertEquals("Packing List", mdBatch.notes[0].title)
        assertEquals(3, mdBatch.notes[0].items.size)
        assertTrue(mdBatch.notes[0].items[1].isChecked)
        assertEquals(0, mdBatch.notes[0].items[0].indentLevel)
        assertEquals(1, mdBatch.notes[0].items[1].indentLevel)
        assertEquals(2, mdBatch.notes[0].items[2].indentLevel)

        val htmlBatch = ImportExportCodec.importFromBytes(
            "doc.html",
            "<html><head><title>Trip Plan</title></head><body><p>Day 1 &amp; 2</p><p>Arrive</p></body></html>"
                .toByteArray(StandardCharsets.UTF_8),
        )
        assertEquals("Trip Plan", htmlBatch.notes[0].title)
        assertEquals("Day 1 & 2\nArrive", htmlBatch.notes[0].body)

        val docxBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("word/document.xml"))
                zos.write(
                    "<w:document><w:body><w:p><w:r><w:t>Hello </w:t></w:r><w:r><w:t>Docs</w:t></w:r></w:p><w:p><w:r><w:t>Line 2</w:t></w:r></w:p></w:body></w:document>"
                        .toByteArray(StandardCharsets.UTF_8),
                )
                zos.closeEntry()
            }
        }.toByteArray()
        val docxBatch = ImportExportCodec.importFromBytes("Meeting_Notes.docx", docxBytes)
        assertEquals(ImportSource.DOCS, docxBatch.source)
        assertEquals("Meeting Notes", docxBatch.notes[0].title)
        assertEquals("Hello Docs\nLine 2", docxBatch.notes[0].body)
    }

    @Test
    fun importsPlainTextListSplitIntoActiveAndCheckedByBlankLineOrStrike() {
        val sample = """
            Games

            C2135
            MHWilds Ascendance
            Xenoblade Genesis

            Bravely Default
            Black Myth Wukong
        """.trimIndent()
        val batch = ImportExportCodec.importFromBytes("games.txt", sample.toByteArray(StandardCharsets.UTF_8))
        val note = batch.notes[0]
        assertTrue(note.isChecklist)
        assertEquals("Games", note.title)
        assertEquals(3, note.activeItems.size)
        assertEquals(2, note.checkedItems.size)
        assertEquals("C2135", note.activeItems[0].text)
        assertEquals("Bravely Default", note.checkedItems[0].text)
        assertEquals("Black Myth Wukong", note.checkedItems[1].text)

        val htmlStrike = """
            <html><head><title>Games</title></head><body>
            <p>C2135</p><p>MHWilds Ascendance</p><hr/>
            <p><s>Bravely Default</s></p>
            <p><span style="text-decoration:line-through">Black Myth Wukong</span></p>
            </body></html>
        """.trimIndent()
        val htmlBatch = ImportExportCodec.importFromBytes("games.html", htmlStrike.toByteArray(StandardCharsets.UTF_8))
        val htmlNote = htmlBatch.notes[0]
        assertTrue(htmlNote.isChecklist)
        assertEquals(2, htmlNote.activeItems.size)
        assertEquals(2, htmlNote.checkedItems.size)
        assertEquals("Bravely Default", htmlNote.checkedItems[0].text)
        assertEquals("Black Myth Wukong", htmlNote.checkedItems[1].text)
    }
}
