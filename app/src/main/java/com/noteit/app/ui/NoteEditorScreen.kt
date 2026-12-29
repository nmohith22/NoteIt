package com.noteit.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noteit.app.data.MatchLocation
import com.noteit.app.data.Note
import com.noteit.app.data.NoteItem
import com.noteit.app.data.NoteTheme
import com.noteit.app.data.SearchEngine
import com.noteit.app.ui.theme.LocalNoteItPalette
import com.noteit.app.ui.theme.LocalReduceMotion
import com.noteit.app.ui.theme.accentColor
import com.noteit.app.ui.theme.inkAccentColor
import com.noteit.app.ui.theme.surfaceColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    initialNote: Note,
    allLabels: List<String>,
    initialSearchQuery: String,
    initialJumpItemId: Long?,
    initialNextItemId: Long,
    onSave: (Note) -> Unit,
    onExit: (Note) -> Unit,
    onDuplicate: (Note) -> Unit,
    onArchive: (Note) -> Unit,
    onTrash: (Note) -> Unit,
    onRestore: (Note) -> Unit,
    onDeleteForever: (Note) -> Unit,
    onCreateLabel: (String) -> Unit,
    onDeleteLabel: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalNoteItPalette.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var draft by remember(initialNote.id) { mutableStateOf(initialNote) }
    var nextId by remember(initialNote.id) { mutableLongStateOf(initialNextItemId) }
    val undoStack = remember(initialNote.id) { mutableStateListOf<Note>() }
    val redoStack = remember(initialNote.id) { mutableStateListOf<Note>() }

    var showColorSheet by remember { mutableStateOf(false) }
    var showLabelSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var confirmDeleteForever by remember { mutableStateOf(false) }
    var showCheckedSection by remember(initialNote.id) { mutableStateOf(false) }

    var findVisible by remember(initialNote.id) { mutableStateOf(initialSearchQuery.isNotBlank()) }
    var findQuery by remember(initialNote.id) { mutableStateOf(initialSearchQuery) }
    var currentMatchIdx by remember(initialNote.id) { mutableIntStateOf(0) }
    var highlightedItemId by remember(initialNote.id) { mutableStateOf(initialJumpItemId) }
    var pendingJumpItemId by remember(initialNote.id, initialJumpItemId) { mutableStateOf(initialJumpItemId) }

    var focusedItemId by remember(initialNote.id) { mutableStateOf<Long?>(null) }
    val focusRequesters = remember { mutableMapOf<Long, FocusRequester>() }
    var pendingFocusItemId by remember { mutableStateOf<Long?>(null) }

    val listState = rememberLazyListState()
    val showCollapsedTitle by remember {
        derivedStateOf { draft.isChecklist && listState.firstVisibleItemIndex > 0 && draft.title.isNotBlank() }
    }
    val findMatches = remember(draft, findQuery) {
        if (findQuery.isBlank()) emptyList() else SearchEngine.findInNoteMatches(draft, findQuery)
    }
    val highlightTransformation = remember(findQuery, palette.matchHighlightBg, palette.matchHighlightFg) {
        if (findQuery.isBlank()) {
            VisualTransformation.None
        } else {
            VisualTransformation { annotated ->
                val ranges = SearchEngine.findHighlightRanges(
                    text = annotated.text,
                    query = findQuery,
                    requireAllTokens = true,
                )
                TransformedText(
                    buildHighlightedText(
                        text = annotated.text,
                        ranges = ranges,
                        highlightBg = palette.matchHighlightBg,
                        highlightFg = palette.matchHighlightFg,
                    ),
                    OffsetMapping.Identity,
                )
            }
        }
    }

    val bgColor = draft.color.surfaceColor(
        isDark = palette.isDark,
        defaultSurface = MaterialTheme.colorScheme.background,
    )
    val accent = draft.color.accentColor(isDark = palette.isDark)
    val textAccent = draft.color.inkAccentColor(isDark = palette.isDark)

    fun commit(next: Note, recordUndo: Boolean = true) {
        if (next == draft) return
        if (recordUndo) {
            if (undoStack.size >= 40) undoStack.removeAt(0)
            undoStack.add(draft)
            redoStack.clear()
        }
        draft = next
        onSave(next)
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        redoStack.add(draft)
        val prev = undoStack.removeAt(undoStack.lastIndex)
        draft = prev
        onSave(prev)
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        undoStack.add(draft)
        val next = redoStack.removeAt(redoStack.lastIndex)
        draft = next
        onSave(next)
    }

    val activeItems = remember(draft.items) { draft.activeItems }
    val checkedItems = remember(draft.items) { draft.checkedItems }

    suspend fun jumpToItem(itemId: Long) {
        val activePos = activeItems.indexOfFirst { it.id == itemId }
        val checkedPos = checkedItems.indexOfFirst { it.id == itemId }
        val targetIndex = when {
            activePos >= 0 -> 1 + activePos
            checkedPos >= 0 -> {
                if (!showCheckedSection) {
                    showCheckedSection = true
                }
                1 + activeItems.size + 1 + 1 + checkedPos
            }
            else -> return
        }
        snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > targetIndex }
        listState.scrollToItem(index = targetIndex, scrollOffset = -220)
        highlightedItemId = itemId
    }

    LaunchedEffect(initialNote.id, pendingJumpItemId) {
        val targetId = pendingJumpItemId ?: return@LaunchedEffect
        val matchIdx = findMatches.indexOfFirst { it.itemId == targetId }
        if (matchIdx >= 0) currentMatchIdx = matchIdx
        jumpToItem(targetId)
        pendingJumpItemId = null
    }

    LaunchedEffect(findMatches.size) {
        if (findMatches.isEmpty()) {
            currentMatchIdx = 0
        } else if (currentMatchIdx >= findMatches.size) {
            currentMatchIdx = 0
        }
    }

    LaunchedEffect(pendingFocusItemId) {
        val target = pendingFocusItemId ?: return@LaunchedEffect
        delay(40)
        focusRequesters[target]?.requestFocus()
        pendingFocusItemId = null
    }

    fun stepMatch(delta: Int) {
        if (findMatches.isEmpty()) return
        val next = (currentMatchIdx + delta + findMatches.size) % findMatches.size
        currentMatchIdx = next
        val target = findMatches[next]
        scope.launch {
            if (target.location == MatchLocation.TITLE) {
                listState.animateScrollToItem(0)
                highlightedItemId = null
            } else if (target.itemId != null) {
                jumpToItem(target.itemId)
            }
        }
    }

    fun addChecklistItem(
        afterItemId: Long? = null,
        initialText: String = "",
        checked: Boolean = false,
        indentLevel: Int = 0,
    ): Long {
        val id = nextId++
        val newItem = NoteItem(
            id = id,
            noteId = draft.id,
            text = initialText,
            isChecked = checked,
            indentLevel = indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL),
        )
        val mutable = draft.items.toMutableList()
        if (afterItemId != null) {
            val pos = mutable.indexOfFirst { it.id == afterItemId }
            if (pos >= 0) mutable.add(pos + 1, newItem) else mutable.add(newItem)
        } else {
            mutable.add(newItem)
        }
        val reindexed = mutable.mapIndexed { idx, it -> it.copy(position = idx) }
        commit(draft.copy(isChecklist = true, items = reindexed))
        return id
    }

    fun changeIndent(itemId: Long, delta: Int) {
        val nextItems = draft.items.map {
            if (it.id == itemId) {
                it.copy(indentLevel = (it.indentLevel + delta).coerceIn(0, NoteItem.MAX_INDENT_LEVEL))
            } else {
                it
            }
        }
        commit(draft.copy(items = nextItems))
    }

    fun insertManyAfter(itemId: Long, lines: List<String>) {
        if (lines.isEmpty()) return
        val mutable = draft.items.toMutableList()
        val idx = mutable.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        val current = mutable[idx]
        mutable[idx] = current.copy(text = lines.first())
        val extra = lines.drop(1).map { line ->
            NoteItem(id = nextId++, noteId = draft.id, text = line, isChecked = current.isChecked)
        }
        mutable.addAll(idx + 1, extra)
        commit(draft.copy(items = mutable.mapIndexed { i, it -> it.copy(position = i) }))
        scope.launch {
            snackbarHostState.showSnackbar("Split pasted text into ${lines.size} items")
        }
    }

    fun moveActiveItem(itemId: Long, delta: Int) {
        val pos = activeItems.indexOfFirst { it.id == itemId }
        val targetPos = pos + delta
        if (pos < 0 || targetPos !in activeItems.indices) return
        val reordered = activeItems.toMutableList()
        val moved = reordered.removeAt(pos)
        reordered.add(targetPos, moved)
        val combined = (reordered + checkedItems).mapIndexed { i, it -> it.copy(position = i) }
        commit(draft.copy(items = combined))
    }

    fun toggleChecklistMode() {
        if (draft.isChecklist) {
            val text = draft.items
                .filter { it.text.isNotBlank() }
                .joinToString("\n") { it.text }
            commit(draft.copy(isChecklist = false, body = text, items = emptyList()))
        } else {
            val lines = SearchEngine.parsePastedLines(draft.body)
            val newItems = if (lines.isEmpty()) {
                listOf(NoteItem(id = nextId++, noteId = draft.id, text = "", position = 0))
            } else {
                lines.mapIndexed { idx, line -> NoteItem(id = nextId++, noteId = draft.id, text = line, position = idx) }
            }
            commit(draft.copy(isChecklist = true, body = "", items = newItems))
        }
    }

    BackHandler {
        if (findVisible) {
            findVisible = false
            findQuery = ""
            highlightedItemId = null
        } else {
            onExit(draft)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = bgColor,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor),
                    navigationIcon = {
                        IconButton(onClick = { onExit(draft) }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Save and go back")
                        }
                    },
                    title = {
                        if (showCollapsedTitle) {
                            Column(
                                modifier = Modifier.clickable {
                                    scope.launch { listState.animateScrollToItem(0) }
                                },
                            ) {
                                Text(
                                    text = draft.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${activeItems.size} open · ${checkedItems.size} done",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = textAccent,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                findVisible = !findVisible
                                if (!findVisible) {
                                    findQuery = ""
                                    highlightedItemId = null
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search in this note")
                        }
                        if (draft.isTrashed) {
                            IconButton(onClick = { onRestore(draft) }) {
                                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore note")
                            }
                            IconButton(onClick = { confirmDeleteForever = true }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete forever")
                            }
                        } else {
                            IconButton(onClick = { commit(draft.copy(isPinned = !draft.isPinned)) }) {
                                Icon(
                                    imageVector = if (draft.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (draft.isPinned) "Unpin note" else "Pin note",
                                )
                            }
                            IconButton(onClick = { onArchive(draft) }) {
                                Icon(
                                    imageVector = if (draft.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = if (draft.isArchived) "Unarchive note" else "Archive note",
                                )
                            }
                            Box {
                                IconButton(onClick = { showMoreMenu = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "More actions")
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (draft.isChecklist) "Convert to plain note" else "Convert to checklist") },
                                        leadingIcon = {
                                            Icon(
                                                if (draft.isChecklist) Icons.AutoMirrored.Outlined.Subject else Icons.Outlined.CheckBox,
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            toggleChecklistMode()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Labels") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showLabelSheet = true
                                        },
                                    )
                                    if (draft.isChecklist && checkedItems.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Uncheck all items") },
                                            leadingIcon = { Icon(Icons.Outlined.CheckBoxOutlineBlank, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                val prev = draft
                                                commit(draft.copy(items = draft.items.map { it.copy(isChecked = false) }))
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = "Unchecked ${checkedItems.size} items",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Short,
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) commit(prev, recordUndo = false)
                                                }
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete checked items (${checkedItems.size})") },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                val prev = draft
                                                val removedCount = checkedItems.size
                                                commit(draft.copy(items = draft.items.filter { !it.isChecked }))
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = "Removed $removedCount checked items",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Long,
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) commit(prev, recordUndo = false)
                                                }
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Make a copy") },
                                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            onDuplicate(draft)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share") },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, draft.title)
                                                putExtra(Intent.EXTRA_TEXT, draft.asShareText())
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share note"))
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Move to trash", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onTrash(draft)
                                        },
                                    )
                                }
                            }
                        }
                    },
                )

                AnimatedVisibility(
                    visible = findVisible,
                    enter = slideInVertically(
                        animationSpec = noteItBounceSpring(reduceMotion),
                        initialOffsetY = { -it },
                    ) + fadeIn(tween(if (reduceMotion) 0 else 150)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(if (reduceMotion) 0 else 120)),
                ) {
                    InNoteFindBar(
                        query = findQuery,
                        matchIndex = currentMatchIdx,
                        matchCount = findMatches.size,
                        onQueryChange = {
                            findQuery = it
                            currentMatchIdx = 0
                            val first = if (it.isBlank()) null else SearchEngine.findInNoteMatches(draft, it).firstOrNull()
                            if (first?.itemId != null) {
                                scope.launch { jumpToItem(first.itemId) }
                            } else {
                                highlightedItemId = null
                            }
                        },
                        onPrev = { stepMatch(-1) },
                        onNext = { stepMatch(1) },
                        onClose = {
                            findVisible = false
                            findQuery = ""
                            highlightedItemId = null
                        },
                    )
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = palette.dockBg,
                    shape = RoundedCornerShape(30.dp),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (draft.isChecklist) {
                            IconButton(
                                onClick = {
                                    val newId = addChecklistItem()
                                    pendingFocusItemId = newId
                                    scope.launch {
                                        delay(50)
                                        listState.animateScrollToItem(1 + activeItems.size)
                                    }
                                },
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add new item", tint = palette.dockFg)
                            }
                        } else {
                            IconButton(onClick = { toggleChecklistMode() }) {
                                Icon(Icons.Outlined.CheckBox, contentDescription = "Switch to checklist", tint = palette.dockFg)
                            }
                        }
                        IconButton(onClick = { showColorSheet = true }) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Change note color", tint = palette.dockFg)
                        }
                        IconButton(onClick = { showLabelSheet = true }) {
                            Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = "Manage labels", tint = palette.dockFg)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (draft.isChecklist) {
                                "${activeItems.size + checkedItems.size}"
                            } else {
                                "${draft.body.split(Regex("\\s+")).count { it.isNotBlank() }}w"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.dockFg.copy(alpha = 0.78f),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        IconButton(
                            onClick = { performUndo() },
                            enabled = undoStack.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Undo",
                                tint = if (undoStack.isNotEmpty()) palette.dockFg else palette.dockFg.copy(alpha = 0.35f),
                            )
                        }
                        IconButton(
                            onClick = { performRedo() },
                            enabled = redoStack.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Redo,
                                contentDescription = "Redo",
                                tint = if (redoStack.isNotEmpty()) palette.dockFg else palette.dockFg.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (draft.theme != NoteTheme.NONE) {
                ThemedGraphicBackdrop(
                    theme = draft.theme,
                    accent = accent,
                    ink = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.matchParentSize(),
                )
            }
        if (draft.isChecklist) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "editor-header") {
                    EditorTitleAndLabels(
                        note = draft,
                        accent = accent,
                        textAccent = textAccent,
                        findQuery = findQuery,
                        onTitleChange = { commit(draft.copy(title = it)) },
                        onOpenLabels = { showLabelSheet = true },
                    )
                }

                itemsIndexed(activeItems, key = { _, item -> item.id }) { idx, item ->
                    val isHighlighted = item.id == highlightedItemId
                    val rowBg by animateColorAsState(
                        targetValue = if (isHighlighted) palette.activeJumpBg else Color.Transparent,
                        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
                        label = "itemJumpHighlight",
                    )
                    ChecklistItemRow(
                        item = item,
                        accent = accent,
                        textAccent = textAccent,
                        isHighlighted = isHighlighted,
                        highlightColor = rowBg,
                        visualTransformation = highlightTransformation,
                        isFocused = focusedItemId == item.id,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < activeItems.lastIndex,
                        canOutdent = item.indentLevel > 0,
                        canIndent = item.indentLevel < NoteItem.MAX_INDENT_LEVEL,
                        focusRequester = focusRequesters.getOrPut(item.id) { FocusRequester() },
                        onFocusChanged = { focused -> if (focused) focusedItemId = item.id },
                        modifier = Modifier.animateItem(
                            fadeInSpec = if (reduceMotion) snap() else tween(180),
                            placementSpec = noteItBounceSpring(reduceMotion),
                            fadeOutSpec = if (reduceMotion) snap() else tween(140),
                        ),
                        onTextChange = { updated ->
                            if (updated.contains('\n')) {
                                val parsed = SearchEngine.parsePastedLines(updated)
                                if (parsed.size > 1) {
                                    insertManyAfter(item.id, parsed)
                                    return@ChecklistItemRow
                                }
                            }
                            val nextItems = draft.items.map {
                                if (it.id == item.id) it.copy(text = updated.replace("\n", "")) else it
                            }
                            commit(draft.copy(items = nextItems))
                        },
                        onEnterPressed = {
                            val newId = addChecklistItem(afterItemId = item.id, indentLevel = item.indentLevel)
                            pendingFocusItemId = newId
                        },
                        onDeleteEmptyBackspace = {
                            val prevId = activeItems.getOrNull(idx - 1)?.id
                            val remaining = draft.items.filter { it.id != item.id }
                            commit(draft.copy(items = remaining.mapIndexed { i, it -> it.copy(position = i) }))
                            if (prevId != null) pendingFocusItemId = prevId
                        },
                        onToggleChecked = { checked ->
                            val nextItems = draft.items.map {
                                if (it.id == item.id) it.copy(isChecked = checked) else it
                            }
                            commit(draft.copy(items = nextItems))
                        },
                        onRemove = {
                            val remaining = draft.items.filter { it.id != item.id }
                            commit(draft.copy(items = remaining.mapIndexed { i, it -> it.copy(position = i) }))
                        },
                        onMoveUp = { moveActiveItem(item.id, -1) },
                        onMoveDown = { moveActiveItem(item.id, +1) },
                        onOutdent = { changeIndent(item.id, -1) },
                        onIndent = { changeIndent(item.id, +1) },
                    )
                }

                item(key = "add-item-row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newId = addChecklistItem()
                                pendingFocusItemId = newId
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = "Add item",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (checkedItems.isNotEmpty()) {
                    item(key = "checked-header") {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (showCheckedSection) 180f else 0f,
                            animationSpec = noteItBounceSpring(reduceMotion),
                            label = "checkedChevron",
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCheckedSection = !showCheckedSection }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = if (showCheckedSection) "Collapse checked items" else "Expand checked items",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(chevronRotation),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Checked items (${checkedItems.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (showCheckedSection) {
                        itemsIndexed(checkedItems, key = { _, item -> item.id }) { _, item ->
                            val isHighlighted = item.id == highlightedItemId
                            val rowBg by animateColorAsState(
                                targetValue = if (isHighlighted) palette.activeJumpBg else Color.Transparent,
                                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
                                label = "checkedJumpHighlight",
                            )
                            ChecklistItemRow(
                                item = item,
                                accent = accent,
                                textAccent = textAccent,
                                isHighlighted = isHighlighted,
                                highlightColor = rowBg,
                                visualTransformation = highlightTransformation,
                                isFocused = focusedItemId == item.id,
                                canMoveUp = false,
                                canMoveDown = false,
                                canOutdent = false,
                                canIndent = false,
                                focusRequester = focusRequesters.getOrPut(item.id) { FocusRequester() },
                                onFocusChanged = { focused -> if (focused) focusedItemId = item.id },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = if (reduceMotion) snap() else tween(180),
                                    placementSpec = noteItBounceSpring(reduceMotion),
                                    fadeOutSpec = if (reduceMotion) snap() else tween(140),
                                ),
                                onTextChange = { updated ->
                                    val nextItems = draft.items.map {
                                        if (it.id == item.id) it.copy(text = updated.replace("\n", "")) else it
                                    }
                                    commit(draft.copy(items = nextItems))
                                },
                                onEnterPressed = {},
                                onDeleteEmptyBackspace = {
                                    val remaining = draft.items.filter { it.id != item.id }
                                    commit(draft.copy(items = remaining.mapIndexed { i, it -> it.copy(position = i) }))
                                },
                                onToggleChecked = { checked ->
                                    val nextItems = draft.items.map {
                                        if (it.id == item.id) it.copy(isChecked = checked) else it
                                    }
                                    commit(draft.copy(items = nextItems))
                                },
                                onRemove = {
                                    val remaining = draft.items.filter { it.id != item.id }
                                    commit(draft.copy(items = remaining.mapIndexed { i, it -> it.copy(position = i) }))
                                },
                                onMoveUp = {},
                                onMoveDown = {},
                                onOutdent = {},
                                onIndent = {},
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp),
            ) {
                EditorTitleAndLabels(
                    note = draft,
                    accent = accent,
                    textAccent = textAccent,
                    findQuery = findQuery,
                    onTitleChange = { commit(draft.copy(title = it)) },
                    onOpenLabels = { showLabelSheet = true },
                )
                if (findVisible && findQuery.isNotBlank() && draft.body.isNotBlank()) {
                    val ranges = remember(draft.body, findQuery) {
                        SearchEngine.findHighlightRanges(draft.body, findQuery, requireAllTokens = true)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = buildHighlightedText(
                                text = draft.body,
                                ranges = ranges,
                                highlightBg = palette.matchHighlightBg,
                                highlightFg = palette.matchHighlightFg,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Text(
                        text = "Close Find to edit full text",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                } else {
                    BasicTextField(
                        value = draft.body,
                        onValueChange = { commit(draft.copy(body = it)) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        decorationBox = { inner ->
                            if (draft.body.isEmpty()) {
                                Text(
                                    text = "Write anything — no length limit",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        },
                    )
                }
            }
        }
        }
    }

    if (showColorSheet) {
        ModalBottomSheet(onDismissRequest = { showColorSheet = false }) {
            ColorPickerRow(
                selected = draft.color,
                onPick = { commit(draft.copy(color = it)) },
                selectedTheme = draft.theme,
                onPickTheme = { commit(draft.copy(theme = it)) },
            )
            Spacer(Modifier.height(16.dp).navigationBarsPadding())
        }
    }

    if (showLabelSheet) {
        LabelPickerSheet(
            allLabels = allLabels,
            selectedLabels = draft.labels,
            onToggleLabel = { label ->
                val updated = if (label in draft.labels) {
                    draft.labels - label
                } else {
                    draft.labels + label
                }
                commit(draft.copy(labels = updated))
            },
            onCreateAndAssign = { name ->
                onCreateLabel(name)
                if (name !in draft.labels) commit(draft.copy(labels = draft.labels + name))
            },
            onDeleteLabel = { label ->
                if (label in draft.labels) commit(draft.copy(labels = draft.labels - label), recordUndo = false)
                onDeleteLabel(label)
            },
            onDismiss = { showLabelSheet = false },
        )
    }

    if (confirmDeleteForever) {
        AlertDialog(
            onDismissRequest = { confirmDeleteForever = false },
            title = { Text("Delete permanently?") },
            text = { Text("This note will be removed forever and cannot be recovered.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteForever = false
                        onDeleteForever(draft)
                    },
                ) {
                    Text("Delete forever", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteForever = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorTitleAndLabels(
    note: Note,
    accent: Color,
    textAccent: Color,
    findQuery: String,
    onTitleChange: (String) -> Unit,
    onOpenLabels: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        BasicTextField(
            value = note.title,
            onValueChange = onTitleChange,
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Black,
            ),
            cursorBrush = SolidColor(accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp),
            decorationBox = { inner ->
                if (note.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                }
                inner()
            },
        )
        if (note.isChecklist) {
            val openCount = note.activeItems.count { it.text.isNotBlank() }
            val doneCount = note.checkedItems.count { it.text.isNotBlank() }
            Text(
                text = "$openCount open · $doneCount done",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = textAccent,
            )
            Spacer(Modifier.height(6.dp))
            RatioBar(
                active = openCount,
                checked = doneCount,
                activeColor = accent,
                checkedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                height = 6.dp,
            )
            Spacer(Modifier.height(10.dp))
        }
        if (note.labels.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                note.labels.forEach { label ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
                        modifier = Modifier.clickable(onClick = onOpenLabels),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        if (findQuery.isNotBlank() && note.title.contains(findQuery, ignoreCase = true)) {
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ChecklistItemRow(
    item: NoteItem,
    accent: Color,
    textAccent: Color,
    isHighlighted: Boolean,
    highlightColor: Color,
    visualTransformation: VisualTransformation,
    isFocused: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canOutdent: Boolean,
    canIndent: Boolean,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onTextChange: (String) -> Unit,
    onEnterPressed: () -> Unit,
    onDeleteEmptyBackspace: () -> Unit,
    onToggleChecked: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onOutdent: () -> Unit,
    onIndent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val indentPadding = (item.indentLevel.coerceIn(0, NoteItem.MAX_INDENT_LEVEL) * 24).dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(highlightColor)
            .padding(start = 6.dp + indentPadding, end = 4.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OrbToggle(
            checked = item.isChecked,
            onCheckedChange = onToggleChecked,
            contentDesc = item.text.ifBlank { "List item" },
            activeColor = accent,
            uncheckedStroke = textAccent,
            checkColor = if (LocalNoteItPalette.current.isDark) Color(0xFF101014) else Color.White,
        )
        BasicTextField(
            value = item.text,
            onValueChange = onTextChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (item.isChecked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(onNext = { onEnterPressed() }),
            visualTransformation = visualTransformation,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace && item.text.isEmpty()) {
                        onDeleteEmptyBackspace()
                        true
                    } else {
                        false
                    }
                }
                .padding(vertical = 10.dp),
            decorationBox = { inner ->
                if (item.text.isEmpty()) {
                    Text(
                        text = "List item",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
                inner()
            },
        )
        if (isFocused && !item.isChecked) {
            if (canOutdent) {
                IconButton(onClick = onOutdent, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.FormatIndentDecrease,
                        contentDescription = "Outdent item",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (canIndent) {
                IconButton(onClick = onIndent, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.FormatIndentIncrease,
                        contentDescription = "Indent item",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (canMoveUp) {
                IconButton(onClick = onMoveUp, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Outlined.ArrowUpward,
                        contentDescription = "Move item up",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (canMoveDown) {
                IconButton(onClick = onMoveDown, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Outlined.ArrowDownward,
                        contentDescription = "Move item down",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (isFocused) {
            IconButton(onClick = onRemove, modifier = Modifier.size(44.dp)) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Remove item",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun InNoteFindBar(
    query: String,
    matchIndex: Int,
    matchCount: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val findFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (query.isEmpty()) findFocusRequester.requestFocus()
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(findFocusRequester)
                    .padding(vertical = 12.dp),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            "Search in this note…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
            if (query.isNotBlank()) {
                Text(
                    text = if (matchCount == 0) "0/0" else "${matchIndex + 1}/$matchCount",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (matchCount == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
            IconButton(onClick = onPrev, enabled = matchCount > 0, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext, enabled = matchCount > 0, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next match")
            }
            IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Close find bar")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun LabelPickerSheet(
    allLabels: List<String>,
    selectedLabels: List<String>,
    onToggleLabel: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onDeleteLabel: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newLabelText by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("Labels", style = MaterialTheme.typography.titleMedium)
            if (allLabels.isNotEmpty()) {
                Text(
                    "Long-press a label to delete it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newLabelText,
                    onValueChange = { newLabelText = it },
                    placeholder = { Text("Create new label") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        val clean = newLabelText.trim()
                        if (clean.isNotEmpty()) {
                            onCreateAndAssign(clean)
                            newLabelText = ""
                        }
                    },
                    enabled = newLabelText.isNotBlank(),
                ) {
                    Text("Add")
                }
            }
            Spacer(Modifier.height(8.dp))
            allLabels.forEach { label ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .combinedClickable(
                            onClick = { onToggleLabel(label) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                pendingDelete = label
                            },
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = label in selectedLabels,
                        onCheckedChange = { onToggleLabel(label) },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    pendingDelete?.let { label ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete label \"$label\"?") },
            text = { Text("This removes the label from all notes. Your notes will not be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteLabel(label)
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}
