package com.noteit.app.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noteit.app.data.AppPalette
import com.noteit.app.data.AppThemeMode
import com.noteit.app.data.CheckboxStyle
import com.noteit.app.data.ImportExportCodec
import com.noteit.app.data.Note
import com.noteit.app.data.NoteColor
import com.noteit.app.data.NoteItem
import com.noteit.app.data.NoteRepository
import com.noteit.app.data.NoteSection
import com.noteit.app.data.SearchFilter
import com.noteit.app.ui.theme.LocalReduceMotion
import com.noteit.app.ui.theme.NoteItTheme
import com.noteit.app.ui.theme.tokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface AppScreen {
    data object Home : AppScreen
    data object Search : AppScreen
    data class Editor(
        val noteId: Long,
        val searchQuery: String = "",
        val jumpItemId: Long? = null,
    ) : AppScreen
}

@Composable
fun NoteItApp(repository: NoteRepository) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isExpandedWidth = config.screenWidthDp >= 840
    val gridColumns = when {
        config.screenWidthDp >= 1000 -> 4
        config.screenWidthDp >= 700 -> 3
        else -> 2
    }

    var notes by remember { mutableStateOf<List<Note>>(emptyList()) }
    var labels by remember { mutableStateOf<List<String>>(emptyList()) }
    var nextItemId by remember { mutableLongStateOf(1L) }
    var sectionName by rememberSaveable { mutableStateOf(NoteSection.NOTES.name) }
    val section = NoteSection.valueOf(sectionName)
    var activeLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeleteLabel by remember { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchFilterName by rememberSaveable { mutableStateOf(SearchFilter.ALL.name) }
    val searchFilter = SearchFilter.valueOf(searchFilterName)
    var screenKind by rememberSaveable { mutableStateOf("home") }
    var previousKind by rememberSaveable { mutableStateOf("home") }
    var editorNoteId by rememberSaveable { mutableLongStateOf(-1L) }
    var editorSearchQuery by rememberSaveable { mutableStateOf("") }
    var editorJumpItemId by rememberSaveable { mutableLongStateOf(-1L) }
    val prefs = remember { context.getSharedPreferences("noteit_prefs", android.content.Context.MODE_PRIVATE) }
    var themeModeKey by rememberSaveable {
        mutableStateOf(prefs.getString("theme_mode", AppThemeMode.SYSTEM.key) ?: AppThemeMode.SYSTEM.key)
    }
    var appPaletteKey by rememberSaveable {
        mutableStateOf(prefs.getString("app_palette", AppPalette.COBALT.key) ?: AppPalette.COBALT.key)
    }
    var dynamicColor by rememberSaveable {
        mutableStateOf(prefs.getBoolean("dynamic_color", false))
    }
    var checkboxStyleKey by rememberSaveable {
        mutableStateOf(prefs.getString("checkbox_style", CheckboxStyle.CIRCLE.key) ?: CheckboxStyle.CIRCLE.key)
    }
    val themeMode = AppThemeMode.fromKey(themeModeKey)
    val appPalette = AppPalette.fromKey(appPaletteKey)
    val checkboxStyle = CheckboxStyle.fromKey(checkboxStyleKey)

    val screen: AppScreen = when (screenKind) {
        "search" -> AppScreen.Search
        "editor" -> if (editorNoteId >= 0L) {
            AppScreen.Editor(
                noteId = editorNoteId,
                searchQuery = editorSearchQuery,
                jumpItemId = editorJumpItemId.takeIf { it >= 0L },
            )
        } else {
            AppScreen.Home
        }
        else -> AppScreen.Home
    }
    val previousScreen: AppScreen = if (previousKind == "search") AppScreen.Search else AppScreen.Home

    fun navigateTo(target: AppScreen, from: AppScreen? = null) {
        if (from != null) {
            previousKind = if (from is AppScreen.Search) "search" else "home"
        }
        when (target) {
            AppScreen.Home -> screenKind = "home"
            AppScreen.Search -> screenKind = "search"
            is AppScreen.Editor -> {
                editorNoteId = target.noteId
                editorSearchQuery = target.searchQuery
                editorJumpItemId = target.jumpItemId ?: -1L
                screenKind = "editor"
            }
        }
    }

    fun setSection(target: NoteSection) {
        sectionName = target.name
    }

    fun setSearchFilter(target: SearchFilter) {
        searchFilterName = target.name
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = withContext(Dispatchers.Default) {
                    ImportExportCodec.exportBackupJson(notes, labels)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
                snackbarHostState.showSnackbar("Exported backup (${notes.size} notes)")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Export failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val fileName = resolveDisplayName(context, uri)
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read selected file")
                }
                val batch = withContext(Dispatchers.Default) {
                    ImportExportCodec.importFromBytes(fileName, bytes)
                }
                val importedCount = repository.importBatch(batch)
                notes = repository.loadAllNotesAsync()
                labels = repository.loadAllLabelsAsync()
                nextItemId = repository.nextItemId()
                val skipped = (batch.notes.size - importedCount) + batch.skippedCount
                val suffix = if (skipped > 0) " ($skipped skipped)" else ""
                snackbarHostState.showSnackbar("Imported $importedCount from ${batch.source.label}$suffix")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    "Import failed — choose a NoteIt backup, Keep export, or Doc file",
                )
            }
        }
    }

    fun launchExportBackup() {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        scope.launch { drawerState.close() }
        exportBackupLauncher.launch("noteit-backup-$stamp.json")
    }

    fun launchImport(mimeTypes: Array<String>) {
        scope.launch { drawerState.close() }
        importFileLauncher.launch(mimeTypes)
    }

    LaunchedEffect(Unit) {
        val (loadedNotes, loadedLabels) = repository.ensureSeededAndLoad()
        notes = loadedNotes
        labels = loadedLabels
        nextItemId = repository.nextItemId()
    }

    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    fun refreshFromDb() {
        scope.launch {
            notes = repository.loadAllNotesAsync()
            labels = repository.loadAllLabelsAsync()
            nextItemId = repository.nextItemId()
        }
    }

    fun updateLocalAndSave(updated: Note) {
        notes = notes.map { if (it.id == updated.id) updated else it }
            .sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }.thenByDescending { it.id })
        scope.launch { repository.saveNote(updated) }
    }

    fun createAndOpenNote(isChecklist: Boolean) {
        scope.launch {
            val initialItems = if (isChecklist) {
                val id = repository.nextItemId()
                nextItemId = id + 1
                listOf("" to false)
            } else {
                emptyList()
            }
            val created = repository.createNote(
                isChecklist = isChecklist,
                labels = if (activeLabel != null) listOf(activeLabel!!) else emptyList(),
                initialItems = initialItems,
            )
            notes = listOf(created) + notes
            nextItemId = repository.nextItemId()
            navigateTo(AppScreen.Editor(noteId = created.id), from = AppScreen.Home)
        }
    }

    fun showUndoSnackbar(message: String, onUndo: () -> Unit) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    fun deleteLabelEverywhere(label: String, announceUndo: Boolean = true) {
        val affectedIds = notes.filter { label in it.labels }.map { it.id }
        labels = labels.filter { it != label }
        notes = notes.map { note ->
            if (label in note.labels) note.copy(labels = note.labels.filter { it != label }) else note
        }
        if (activeLabel == label) activeLabel = null
        scope.launch {
            repository.deleteLabel(label)
        }
        if (announceUndo) {
            showUndoSnackbar("Deleted label \"$label\"") {
                scope.launch {
                    repository.restoreLabel(label, affectedIds)
                    labels = repository.loadAllLabelsAsync()
                    notes = repository.loadAllNotesAsync()
                }
            }
        }
    }

    val visibleNotes = remember(notes, section, activeLabel) {
        notes.filter { note ->
            when {
                activeLabel != null -> !note.isTrashed && activeLabel in note.labels
                section == NoteSection.NOTES -> !note.isArchived && !note.isTrashed
                section == NoteSection.ARCHIVE -> note.isArchived && !note.isTrashed
                else -> note.isTrashed
            }
        }
    }

    NoteItTheme(
        darkTheme = useDark,
        dynamicColor = dynamicColor,
        appPalette = appPalette,
        checkboxStyle = checkboxStyle,
    ) {
        val reduceMotion = LocalReduceMotion.current
        AnimatedContent(
            targetState = screen,
            contentKey = { s ->
                when (s) {
                    AppScreen.Home -> "home"
                    AppScreen.Search -> "search"
                    is AppScreen.Editor -> "editor-${s.noteId}"
                }
            },
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    when {
                        targetState is AppScreen.Search -> {
                            (slideInVertically(
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                                initialOffsetY = { it / 3 },
                            ) + fadeIn(tween(180))) togetherWith fadeOut(tween(120))
                        }
                        initialState is AppScreen.Search && targetState is AppScreen.Home -> {
                            fadeIn(tween(160)) togetherWith (slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(tween(140)))
                        }
                        targetState is AppScreen.Editor -> {
                            (slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.70f, stiffness = 380f),
                                initialOffsetX = { it / 2 },
                            ) + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)) + fadeIn(tween(160))) togetherWith
                                (slideOutHorizontally(targetOffsetX = { -it / 6 }) + fadeOut(tween(140)))
                        }
                        else -> {
                            (slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 380f),
                                initialOffsetX = { -it / 4 },
                            ) + fadeIn(tween(160))) togetherWith
                                (slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(tween(140)))
                        }
                    }
                }
            },
            label = "screenTransition",
        ) { current ->
        when (current) {
            is AppScreen.Editor -> {
                val note = notes.firstOrNull { it.id == current.noteId }
                if (note == null) {
                    if (notes.isNotEmpty()) {
                        LaunchedEffect(Unit) { navigateTo(previousScreen) }
                    }
                } else {
                    NoteEditorScreen(
                        initialNote = note,
                        allLabels = labels,
                        initialSearchQuery = current.searchQuery,
                        initialJumpItemId = current.jumpItemId,
                        initialNextItemId = nextItemId,
                        onSave = { updated -> updateLocalAndSave(updated) },
                        onExit = { finalDraft ->
                            navigateTo(previousScreen)
                            if (finalDraft.isEmpty && !finalDraft.isTrashed) {
                                scope.launch {
                                    repository.deleteNoteForever(finalDraft.id)
                                    notes = notes.filter { it.id != finalDraft.id }
                                    snackbarHostState.showSnackbar("Empty note discarded")
                                }
                            } else {
                                updateLocalAndSave(finalDraft)
                            }
                        },
                        onDuplicate = { source ->
                            scope.launch {
                                val copy = repository.createNote(
                                    title = source.title,
                                    body = source.body,
                                    isChecklist = source.isChecklist,
                                    color = source.color,
                                    theme = source.theme,
                                    isPinned = false,
                                    labels = source.labels,
                                    initialItems = emptyList(),
                                )
                                val copiedNote = if (source.items.isNotEmpty()) {
                                    var next = repository.nextItemId()
                                    val itemsCopy = source.items.sortedBy { it.position }.mapIndexed { idx, item ->
                                        item.copy(id = next++, noteId = copy.id, position = idx)
                                    }
                                    copy.copy(items = itemsCopy).also { repository.saveNote(it) }
                                } else {
                                    copy
                                }
                                notes = listOf(copiedNote) + notes
                                nextItemId = repository.nextItemId()
                                navigateTo(AppScreen.Editor(noteId = copiedNote.id))
                            }
                        },
                        onArchive = { target ->
                            val prev = target
                            val updated = target.copy(isArchived = !target.isArchived, isPinned = false)
                            updateLocalAndSave(updated)
                            navigateTo(previousScreen)
                            showUndoSnackbar(
                                if (updated.isArchived) "Note archived" else "Note unarchived",
                            ) { updateLocalAndSave(prev) }
                        },
                        onTrash = { target ->
                            val prev = target
                            val updated = target.copy(isTrashed = true, isPinned = false)
                            updateLocalAndSave(updated)
                            navigateTo(previousScreen)
                            showUndoSnackbar("Note moved to Trash") { updateLocalAndSave(prev) }
                        },
                        onRestore = { target ->
                            val updated = target.copy(isTrashed = false)
                            updateLocalAndSave(updated)
                            navigateTo(previousScreen)
                            scope.launch { snackbarHostState.showSnackbar("Note restored") }
                        },
                        onDeleteForever = { target ->
                            scope.launch {
                                repository.deleteNoteForever(target.id)
                                notes = notes.filter { it.id != target.id }
                                navigateTo(previousScreen)
                                snackbarHostState.showSnackbar("Note deleted forever")
                            }
                        },
                        onCreateLabel = { newLabel ->
                            scope.launch {
                                repository.createLabel(newLabel)
                                labels = repository.loadAllLabelsAsync()
                            }
                        },
                        onDeleteLabel = { label ->
                            deleteLabelEverywhere(label, announceUndo = false)
                        },
                    )
                }
            }

            is AppScreen.Search -> {
                BackHandler {
                    navigateTo(AppScreen.Home)
                }
                SearchScreen(
                    notes = notes,
                    query = searchQuery,
                    filter = searchFilter,
                    onQueryChange = { searchQuery = it },
                    onFilterChange = { setSearchFilter(it) },
                    onBack = { navigateTo(AppScreen.Home) },
                    onOpenMatch = { note, match, q ->
                        navigateTo(
                            AppScreen.Editor(
                                noteId = note.id,
                                searchQuery = q,
                                jumpItemId = match?.itemId,
                            ),
                            from = AppScreen.Search,
                        )
                    },
                    onToggleItemChecked = { noteId, itemId, checked ->
                        notes = notes.map { note ->
                            if (note.id != noteId) note
                            else note.copy(
                                items = note.items.map { item ->
                                    if (item.id == itemId) item.copy(isChecked = checked) else item
                                },
                                updatedAt = System.currentTimeMillis(),
                            )
                        }
                        scope.launch { repository.toggleItemChecked(noteId, itemId, checked) }
                    },
                )
            }

            is AppScreen.Home -> {
                BackHandler(enabled = drawerState.isOpen || selectedIds.isNotEmpty() || activeLabel != null || section != NoteSection.NOTES) {
                    when {
                        drawerState.isOpen -> scope.launch { drawerState.close() }
                        selectedIds.isNotEmpty() -> selectedIds = emptySet()
                        activeLabel != null -> activeLabel = null
                        section != NoteSection.NOTES -> setSection(NoteSection.NOTES)
                    }
                }

                val drawerContent: @Composable () -> Unit = {
                    DrawerBody(
                        section = section,
                        activeLabel = activeLabel,
                        labels = labels,
                        themeMode = themeMode,
                        appPalette = appPalette,
                        dynamicColor = dynamicColor,
                        checkboxStyle = checkboxStyle,
                        onSelectSection = { target ->
                            setSection(target)
                            activeLabel = null
                            selectedIds = emptySet()
                            scope.launch { drawerState.close() }
                        },
                        onSelectLabel = { label ->
                            activeLabel = label
                            setSection(NoteSection.NOTES)
                            selectedIds = emptySet()
                            scope.launch { drawerState.close() }
                        },
                        onDeleteLabelRequest = { label ->
                            pendingDeleteLabel = label
                        },
                        onSelectThemeMode = { mode ->
                            themeModeKey = mode.key
                            prefs.edit().putString("theme_mode", mode.key).apply()
                        },
                        onSelectAppPalette = { pal ->
                            appPaletteKey = pal.key
                            dynamicColor = false
                            prefs.edit().putString("app_palette", pal.key).putBoolean("dynamic_color", false).apply()
                        },
                        onToggleDynamic = {
                            dynamicColor = !dynamicColor
                            prefs.edit().putBoolean("dynamic_color", dynamicColor).apply()
                        },
                        onSelectCheckboxStyle = { style ->
                            checkboxStyleKey = style.key
                            prefs.edit().putString("checkbox_style", style.key).apply()
                        },
                        onExportBackup = { launchExportBackup() },
                        onImportBackup = { launchImport(arrayOf("application/json", "*/*")) },
                        onImportKeepOrDocs = {
                            launchImport(
                                arrayOf(
                                    "application/zip",
                                    "application/json",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/html",
                                    "text/plain",
                                    "text/markdown",
                                    "*/*",
                                ),
                            )
                        },
                    )
                }

                val homeContent: @Composable () -> Unit = {
                    HomeScreen(
                        section = section,
                        activeLabel = activeLabel,
                        allLabels = labels,
                        notes = visibleNotes,
                        isGridView = isGridView,
                        columnCount = gridColumns,
                        selectedIds = selectedIds,
                        snackbarHostState = snackbarHostState,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onSelectSection = { target ->
                            setSection(target)
                            activeLabel = null
                            selectedIds = emptySet()
                        },
                        onSelectLabel = { label ->
                            activeLabel = label
                            if (label != null) setSection(NoteSection.NOTES)
                            selectedIds = emptySet()
                        },
                        onDeleteLabelRequest = { label ->
                            pendingDeleteLabel = label
                        },
                        onOpenSearch = {
                            navigateTo(AppScreen.Search, from = AppScreen.Home)
                        },
                        onToggleView = { isGridView = !isGridView },
                        onCreateNote = { createAndOpenNote(isChecklist = false) },
                        onCreateChecklist = { createAndOpenNote(isChecklist = true) },
                        onOpenNote = { note ->
                            navigateTo(AppScreen.Editor(noteId = note.id), from = AppScreen.Home)
                        },
                        onToggleSelect = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onClearSelection = { selectedIds = emptySet() },
                        onPinSelected = {
                            val targets = notes.filter { it.id in selectedIds }
                            val pin = targets.any { !it.isPinned }
                            targets.forEach { updateLocalAndSave(it.copy(isPinned = pin)) }
                            selectedIds = emptySet()
                        },
                        onArchiveSelected = {
                            val targets = notes.filter { it.id in selectedIds }
                            val archive = section != NoteSection.ARCHIVE
                            targets.forEach { updateLocalAndSave(it.copy(isArchived = archive, isPinned = false)) }
                            selectedIds = emptySet()
                            showUndoSnackbar(
                                if (archive) "${targets.size} archived" else "${targets.size} unarchived",
                            ) {
                                targets.forEach { updateLocalAndSave(it) }
                            }
                        },
                        onTrashSelected = {
                            val targets = notes.filter { it.id in selectedIds }
                            targets.forEach { updateLocalAndSave(it.copy(isTrashed = true, isPinned = false)) }
                            selectedIds = emptySet()
                            showUndoSnackbar("${targets.size} moved to Trash") {
                                targets.forEach { updateLocalAndSave(it) }
                            }
                        },
                        onRestoreSelected = {
                            val targets = notes.filter { it.id in selectedIds }
                            targets.forEach { updateLocalAndSave(it.copy(isTrashed = false)) }
                            selectedIds = emptySet()
                            scope.launch { snackbarHostState.showSnackbar("Restored ${targets.size}") }
                        },
                        onDeleteForeverSelected = {
                            val ids = selectedIds.toList()
                            selectedIds = emptySet()
                            scope.launch {
                                ids.forEach { repository.deleteNoteForever(it) }
                                refreshFromDb()
                                snackbarHostState.showSnackbar("Deleted ${ids.size} permanently")
                            }
                        },
                        onColorSelected = { color ->
                            notes.filter { it.id in selectedIds }.forEach {
                                updateLocalAndSave(it.copy(color = color))
                            }
                            selectedIds = emptySet()
                        },
                        onEmptyTrash = {
                            scope.launch {
                                repository.emptyTrash()
                                refreshFromDb()
                                snackbarHostState.showSnackbar("Trash emptied")
                            }
                        },
                    )
                }

                if (isExpandedWidth) {
                    PermanentNavigationDrawer(
                        drawerContent = {
                            PermanentDrawerSheet(modifier = Modifier.width(264.dp)) {
                                drawerContent()
                            }
                        },
                        content = homeContent,
                    )
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                                drawerContent()
                            }
                        },
                        content = homeContent,
                    )
                }
            }
        }
        pendingDeleteLabel?.let { label ->
            AlertDialog(
                onDismissRequest = { pendingDeleteLabel = null },
                title = { Text("Delete label \"$label\"?") },
                text = { Text("This removes the label from all notes. Your notes will not be deleted.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDeleteLabel = null
                            scope.launch { drawerState.close() }
                            deleteLabelEverywhere(label, announceUndo = true)
                        },
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteLabel = null }) { Text("Cancel") }
                },
            )
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun DrawerBody(
    section: NoteSection,
    activeLabel: String?,
    labels: List<String>,
    themeMode: AppThemeMode,
    appPalette: AppPalette,
    dynamicColor: Boolean,
    checkboxStyle: CheckboxStyle,
    onSelectSection: (NoteSection) -> Unit,
    onSelectLabel: (String) -> Unit,
    onDeleteLabelRequest: (String) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAppPalette: (AppPalette) -> Unit,
    onToggleDynamic: () -> Unit,
    onSelectCheckboxStyle: (CheckboxStyle) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onImportKeepOrDocs: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = "NoteIt",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
        )
        Text(
            text = "Abstract index · Zero limits",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        )
        Spacer(Modifier.height(4.dp))
        NavigationDrawerItem(
            label = { Text("Notes") },
            icon = { Icon(Icons.Outlined.Lightbulb, contentDescription = null) },
            selected = section == NoteSection.NOTES && activeLabel == null,
            onClick = { onSelectSection(NoteSection.NOTES) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        if (labels.isNotEmpty()) {
            val haptics = LocalHapticFeedback.current
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp))
            Text(
                text = "Labels",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            labels.forEach { label ->
                val isSelected = activeLabel == label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        )
                        .combinedClickable(
                            onClick = { onSelectLabel(label) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteLabelRequest(label)
                            },
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Label,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp))
        NavigationDrawerItem(
            label = { Text("Archive") },
            icon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
            selected = section == NoteSection.ARCHIVE && activeLabel == null,
            onClick = { onSelectSection(NoteSection.ARCHIVE) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        NavigationDrawerItem(
            label = { Text("Trash") },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
            selected = section == NoteSection.TRASH && activeLabel == null,
            onClick = { onSelectSection(NoteSection.TRASH) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp))
        Text(
            text = "App theme & colors",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppThemeMode.entries.forEach { mode ->
                val selected = mode == themeMode
                androidx.compose.material3.Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onSelectThemeMode(mode) },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppPalette.entries.forEach { pal ->
                val selected = !dynamicColor && pal == appPalette
                androidx.compose.material3.Surface(
                    shape = CircleShape,
                    color = pal.tokens().swatch,
                    border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onBackground) else null,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.RadioButton) { onSelectAppPalette(pal) }
                        .semantics { contentDescription = "${pal.label} accent color" },
                ) {
                    if (selected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch, onClick = onToggleDynamic)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text("Wallpaper colors (Dynamic)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = dynamicColor, onCheckedChange = null)
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp))
        Text(
            text = "Checkbox style",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CheckboxStyle.entries.forEach { style ->
                val selected = style == checkboxStyle
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onSelectCheckboxStyle(style) },
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        CheckboxGlyph(
                            style = style,
                            checked = true,
                            fill = MaterialTheme.colorScheme.primary,
                            activeColor = MaterialTheme.colorScheme.primary,
                            uncheckedStroke = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkColor = MaterialTheme.colorScheme.onPrimary,
                            glyphSize = 16.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp))
        Text(
            text = "Data & Backup",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        NavigationDrawerItem(
            label = { Text("Export backup (.json)") },
            icon = { Icon(Icons.Outlined.FileUpload, contentDescription = null) },
            selected = false,
            onClick = onExportBackup,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        NavigationDrawerItem(
            label = { Text("Restore backup") },
            icon = { Icon(Icons.Outlined.Restore, contentDescription = null) },
            selected = false,
            onClick = onImportBackup,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        NavigationDrawerItem(
            label = { Text("Import Keep / Docs") },
            icon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
            selected = false,
            onClick = onImportKeepOrDocs,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return c.getString(idx) ?: uri.lastPathSegment.orEmpty()
        }
    }
    return uri.lastPathSegment.orEmpty()
}
