package com.noteit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noteit.app.data.MatchLocation
import com.noteit.app.data.Note
import com.noteit.app.data.NoteColor
import com.noteit.app.data.SearchEngine
import com.noteit.app.data.SearchFilter
import com.noteit.app.data.SearchMatch
import com.noteit.app.data.SearchResult
import com.noteit.app.ui.theme.LocalNoteItPalette
import com.noteit.app.ui.theme.accentColor
import com.noteit.app.ui.theme.inkAccentColor
import com.noteit.app.ui.theme.surfaceColor
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    notes: List<Note>,
    query: String,
    filter: SearchFilter,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onBack: () -> Unit,
    onOpenMatch: (note: Note, match: SearchMatch?, query: String) -> Unit,
    onToggleItemChecked: (noteId: Long, itemId: Long, checked: Boolean) -> Unit,
) {
    val palette = LocalNoteItPalette.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val expandedResults = remember { mutableStateMapOf<Long, Boolean>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (query.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    val results = remember(notes, query, filter) {
        SearchEngine.searchNotes(notes, query, filter, includeArchived = true, includeTrashed = false)
    }
    val totalMatchingItems = remember(results) { results.sumOf { it.totalMatchCount } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.dockBg)
                    .statusBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.dockFg,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            color = palette.dockFg,
                            fontWeight = FontWeight.Bold,
                        ),
                        cursorBrush = SolidColor(palette.dockAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .padding(vertical = 10.dp),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "Find inside notes…",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.dockFg.copy(alpha = 0.50f),
                                )
                            }
                            inner()
                        },
                    )
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = palette.dockFg,
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(if (query.isNotEmpty()) palette.dockAccent else palette.dockFg.copy(alpha = 0.22f)),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchFilter.entries.forEach { chip ->
                        val selected = filter == chip
                        Surface(
                            shape = CircleShape,
                            color = if (selected) palette.dockAccent else palette.dockFg.copy(alpha = 0.12f),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .clickable { onFilterChange(chip) },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) Color.White else palette.dockFg,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            if (query.isBlank()) {
                SearchDiscoveryView(
                    notes = notes,
                    onPickSuggestion = { onQueryChange(it) },
                    onOpenNote = { onOpenMatch(it, null, "") },
                )
            } else if (results.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "No matches for \"$query\"",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (filter != SearchFilter.ALL) {
                            "Switch filter back to All to search everything."
                        } else {
                            "Checked items and archived notes are included automatically."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (filter != SearchFilter.ALL) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { onFilterChange(SearchFilter.ALL) }) {
                            Text("Show all matches")
                        }
                    }
                }
            } else {
                Text(
                    text = "$totalMatchingItems match${if (totalMatchingItems == 1) "" else "es"} · ${results.size} note${if (results.size == 1) "" else "s"} · tap any row to jump",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(results, key = { _, it -> it.note.id }) { idx, result ->
                        SearchResultCard(
                            result = result,
                            isExpanded = expandedResults[result.note.id] == true,
                            onToggleExpand = {
                                expandedResults[result.note.id] = !(expandedResults[result.note.id] == true)
                            },
                            onOpenNoteHeader = { onOpenMatch(result.note, null, query) },
                            onOpenMatch = { match -> onOpenMatch(result.note, match, query) },
                            onToggleItemChecked = { nId, iId, checked ->
                                onToggleItemChecked(nId, iId, checked)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val res = snackbarHostState.showSnackbar(
                                        message = if (checked) "Moved to Checked items" else "Moved back to Active",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        onToggleItemChecked(nId, iId, !checked)
                                    }
                                }
                            },
                            modifier = Modifier
                                .animateItem()
                                .bouncySlideIn(delayMillis = (idx * 45).coerceAtMost(200), offsetY = 52f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchDiscoveryView(
    notes: List<Note>,
    onPickSuggestion: (String) -> Unit,
    onOpenNote: (Note) -> Unit,
) {
    val activeCount = notes.count { !it.isTrashed }
    val totalItems = notes.filter { !it.isTrashed && it.isChecklist }.sumOf { it.items.size }
    val checkedItems = notes.filter { !it.isTrashed && it.isChecklist }.sumOf { it.checkedItems.size }

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Index depth",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Live across $activeCount notes and $totalItems items ($checkedItems done). Every matching line opens directly inside its note.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("olive oil", "passport", "vinegar", "butter").forEach { suggestion ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onPickSuggestion(suggestion) },
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
        val recent = notes.filter { !it.isTrashed && !it.isArchived }.take(4)
        if (recent.isNotEmpty()) {
            item {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(recent, key = { "recent-${it.id}" }) { note ->
                Surface(
                    shape = sculpturalShape(note.id, compact = true),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sculpturalShape(note.id, compact = true))
                        .clickable { onOpenNote(note) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (note.isChecklist) Icons.Outlined.RadioButtonUnchecked else Icons.Outlined.Description,
                            contentDescription = null,
                            tint = note.color.accentColor(LocalNoteItPalette.current.isDark),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title.ifBlank { "Untitled note" },
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = if (note.isChecklist) {
                                "${note.activeItems.size} open · ${note.checkedItems.size} done"
                            } else {
                                val words = note.body.split(Regex("\\s+")).count { it.isNotBlank() }
                                "Note · $words words"
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: SearchResult,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenNoteHeader: () -> Unit,
    onOpenMatch: (SearchMatch) -> Unit,
    onToggleItemChecked: (noteId: Long, itemId: Long, checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoteItPalette.current
    val note = result.note
    val bgColor = note.color.surfaceColor(
        isDark = palette.isDark,
        defaultSurface = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
    val accent = note.color.accentColor(isDark = palette.isDark)
    val textAccent = note.color.inkAccentColor(isDark = palette.isDark)
    val shape = sculpturalShape(note.id, compact = true)
    val border = if (note.color == NoteColor.DEFAULT) {
        BorderStroke(1.2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
    } else {
        null
    }
    val visibleCap = 6
    val shownMatches = if (isExpanded) result.matches else result.matches.take(visibleCap)
    val hiddenCount = result.matches.size - shownMatches.size

    Surface(
        shape = shape,
        color = bgColor,
        border = border,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenNoteHeader)
                    .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${result.totalMatchCount}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum",
                        ),
                        color = textAccent,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = buildHighlightedText(
                                text = note.title.ifBlank { "Untitled note" },
                                ranges = result.titleRanges,
                                highlightBg = palette.matchHighlightBg,
                                highlightFg = palette.matchHighlightFg,
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (note.isPinned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        if (note.isArchived) {
                            Spacer(Modifier.width(6.dp))
                            StatusBadge("Archived")
                        }
                    }
                    val breakdown = buildList {
                        if (result.activeMatchCount > 0) add("${result.activeMatchCount} open")
                        if (result.checkedMatchCount > 0) add("${result.checkedMatchCount} done")
                    }.joinToString(" · ")
                    Text(
                        text = breakdown.ifEmpty { "Title or label match" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    )
                }
            }

            if (shownMatches.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                shownMatches.forEachIndexed { idx, match ->
                    InlineMatchRow(
                        match = match,
                        accent = accent,
                        textAccent = textAccent,
                        onOpen = { onOpenMatch(match) },
                        onToggleChecked = {
                            if (match.itemId != null) {
                                onToggleItemChecked(
                                    note.id,
                                    match.itemId,
                                    match.location != MatchLocation.CHECKED_ITEM,
                                )
                            }
                        },
                    )
                    if (idx < shownMatches.lastIndex || hiddenCount > 0 || isExpanded) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                            modifier = Modifier.padding(start = 52.dp),
                        )
                    }
                }
            }

            if (result.matches.size > visibleCap) {
                TextButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Text(
                        if (isExpanded) "Show fewer" else "Show all ${result.matches.size} matches",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineMatchRow(
    match: SearchMatch,
    accent: Color,
    textAccent: Color,
    onOpen: () -> Unit,
    onToggleChecked: () -> Unit,
) {
    val palette = LocalNoteItPalette.current
    val isChecked = match.location == MatchLocation.CHECKED_ITEM
    val isChecklistItem = match.itemId != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isChecklistItem) {
            OrbToggle(
                checked = isChecked,
                onCheckedChange = { onToggleChecked() },
                contentDesc = match.snippet,
                activeColor = accent,
                uncheckedStroke = textAccent,
                checkColor = if (palette.isDark) Color(0xFF101014) else Color.White,
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Subject,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                text = buildHighlightedText(
                    text = match.snippet,
                    ranges = match.highlightRanges,
                    highlightBg = palette.matchHighlightBg,
                    highlightFg = palette.matchHighlightFg,
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (isChecked) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (isChecked || match.bodyLineNumber != null) {
                Spacer(Modifier.height(3.dp))
                StatusBadge(if (isChecked) "Done" else "Line ${match.bodyLineNumber}")
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = "Jump to match",
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f),
            modifier = Modifier.padding(start = 6.dp).size(18.dp),
        )
    }
}

@Composable
private fun StatusBadge(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
