package com.noteit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noteit.app.data.Note
import com.noteit.app.data.NoteColor
import com.noteit.app.data.NoteSection
import com.noteit.app.data.NoteTheme
import com.noteit.app.ui.theme.LocalNoteItPalette
import com.noteit.app.ui.theme.accentColor
import com.noteit.app.ui.theme.surfaceColor
import com.noteit.app.ui.theme.swatchColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    section: NoteSection,
    activeLabel: String?,
    allLabels: List<String>,
    notes: List<Note>,
    isGridView: Boolean,
    columnCount: Int,
    selectedIds: Set<Long>,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onSelectSection: (NoteSection) -> Unit,
    onSelectLabel: (String?) -> Unit,
    onDeleteLabelRequest: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onToggleView: () -> Unit,
    onCreateNote: () -> Unit,
    onCreateChecklist: () -> Unit,
    onOpenNote: (Note) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onPinSelected: () -> Unit,
    onArchiveSelected: () -> Unit,
    onTrashSelected: () -> Unit,
    onRestoreSelected: () -> Unit,
    onDeleteForeverSelected: () -> Unit,
    onColorSelected: (NoteColor) -> Unit,
    onEmptyTrash: () -> Unit,
) {
    var showColorSheet by remember { mutableStateOf(false) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    val inSelectionMode = selectedIds.isNotEmpty()

    val pinned = remember(notes, section, activeLabel) {
        if (section == NoteSection.NOTES && activeLabel == null) notes.filter { it.isPinned } else emptyList()
    }
    val others = remember(notes, section, activeLabel) {
        if (section == NoteSection.NOTES && activeLabel == null) notes.filter { !it.isPinned } else notes
    }
    val totalActiveItems = remember(notes) {
        notes.filter { it.isChecklist }.sumOf { it.activeItems.count { item -> item.text.isNotBlank() } }
    }
    val totalCheckedItems = remember(notes) {
        notes.filter { it.isChecklist }.sumOf { it.checkedItems.count { item -> item.text.isNotBlank() } }
    }
    val gridColumns = if (isGridView) columnCount else 1

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (inSelectionMode) {
                SelectionTopBar(
                    count = selectedIds.size,
                    section = section,
                    allPinned = notes.filter { it.id in selectedIds }.all { it.isPinned },
                    onClose = onClearSelection,
                    onPin = onPinSelected,
                    onColor = { showColorSheet = true },
                    onArchive = onArchiveSelected,
                    onTrash = onTrashSelected,
                    onRestore = onRestoreSelected,
                    onDeleteForever = onDeleteForeverSelected,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(gridColumns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = if (inSelectionMode) 8.dp else 0.dp,
                    bottom = 112.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 12.dp,
            ) {
                if (!inSelectionMode) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "abstract-masthead") {
                        AbstractMasthead(
                            section = section,
                            activeLabel = activeLabel,
                            allLabels = allLabels,
                            noteCount = notes.size,
                            activeItems = totalActiveItems,
                            checkedItems = totalCheckedItems,
                            isGridView = isGridView,
                            onSelectSection = onSelectSection,
                            onSelectLabel = onSelectLabel,
                            onDeleteLabelRequest = onDeleteLabelRequest,
                            onToggleView = onToggleView,
                        )
                    }
                }

                if (section == NoteSection.TRASH && notes.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "trash-banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Held in Trash until deleted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { confirmEmptyTrash = true }) {
                                    Text("Empty")
                                }
                            }
                        }
                    }
                }

                if (notes.isEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine, key = "empty-state") {
                        EmptySectionState(
                            section = section,
                            activeLabel = activeLabel,
                            onCreateNote = onCreateNote,
                            onCreateChecklist = onCreateChecklist,
                        )
                    }
                } else {
                    if (pinned.isNotEmpty()) {
                        itemsIndexed(
                            items = pinned,
                            span = { _, _ -> StaggeredGridItemSpan.FullLine },
                            key = { _, it -> "pin-${it.id}" },
                        ) { idx, note ->
                            NoteCard(
                                note = note,
                                isSelected = note.id in selectedIds,
                                isFeatured = true,
                                onClick = {
                                    if (inSelectionMode) onToggleSelect(note.id) else onOpenNote(note)
                                },
                                onLongClick = { onToggleSelect(note.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .bouncySlideIn(delayMillis = (idx * 55).coerceAtMost(240), offsetY = 72f),
                            )
                        }
                    }

                    if (others.isNotEmpty()) {
                        if (pinned.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine, key = "divider-stream") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "stream",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${others.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                        itemsIndexed(others, key = { _, it -> it.id }) { idx, note ->
                            NoteCard(
                                note = note,
                                isSelected = note.id in selectedIds,
                                isFeatured = !isGridView,
                                onClick = {
                                    if (inSelectionMode) onToggleSelect(note.id) else onOpenNote(note)
                                },
                                onLongClick = { onToggleSelect(note.id) },
                                modifier = Modifier
                                    .animateItem()
                                    .bouncySlideIn(delayMillis = (110 + idx * 45).coerceAtMost(320), offsetY = 64f),
                            )
                        }
                    }
                }
            }

            if (!inSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(106.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                ),
                            ),
                        ),
                )
                FloatingCommandDock(
                    onOpenSearch = onOpenSearch,
                    onCreateNote = onCreateNote,
                    onCreateChecklist = onCreateChecklist,
                    onOpenDrawer = onOpenDrawer,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                        .bouncySlideIn(delayMillis = 120, offsetY = 120f),
                )
            }
        }
    }

    if (showColorSheet) {
        ModalBottomSheet(onDismissRequest = { showColorSheet = false }) {
            ColorPickerRow(
                selected = NoteColor.DEFAULT,
                onPick = {
                    onColorSelected(it)
                    showColorSheet = false
                },
                title = "Shift surface tone",
            )
            Spacer(Modifier.height(16.dp).navigationBarsPadding())
        }
    }

    if (confirmEmptyTrash) {
        AlertDialog(
            onDismissRequest = { confirmEmptyTrash = false },
            title = { Text("Empty trash?") },
            text = { Text("All ${notes.size} note${if (notes.size == 1) "" else "s"} in Trash will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmEmptyTrash = false
                        onEmptyTrash()
                    },
                ) {
                    Text("Delete forever", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmptyTrash = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AbstractMasthead(
    section: NoteSection,
    activeLabel: String?,
    allLabels: List<String>,
    noteCount: Int,
    activeItems: Int,
    checkedItems: Int,
    isGridView: Boolean,
    onSelectSection: (NoteSection) -> Unit,
    onSelectLabel: (String?) -> Unit,
    onDeleteLabelRequest: (String) -> Unit,
    onToggleView: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeLabel ?: if (section == NoteSection.NOTES) "NoteIt" else section.label,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.2).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (activeItems + checkedItems > 0) {
                        "$noteCount notes · $activeItems open · $checkedItems done"
                    } else {
                        "$noteCount notes"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MastheadSculpture(
                primary = MaterialTheme.colorScheme.primary,
                secondary = MaterialTheme.colorScheme.secondary,
                tertiary = MaterialTheme.colorScheme.tertiary,
                ink = MaterialTheme.colorScheme.onBackground,
            )
            IconButton(onClick = onToggleView) {
                Icon(
                    imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                    contentDescription = if (isGridView) "Switch to single-column view" else "Switch to grid view",
                )
            }
        }

        if (activeItems + checkedItems > 0) {
            Spacer(Modifier.height(12.dp))
            RatioBar(
                active = activeItems,
                checked = checkedItems,
                activeColor = MaterialTheme.colorScheme.primary,
                checkedColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                height = 6.dp,
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RailPill(
                label = "All",
                selected = section == NoteSection.NOTES && activeLabel == null,
                onClick = {
                    onSelectLabel(null)
                    onSelectSection(NoteSection.NOTES)
                },
            )
            allLabels.forEach { label ->
                RailPill(
                    label = label,
                    selected = activeLabel == label,
                    onClick = { onSelectLabel(label) },
                    onLongClick = { onDeleteLabelRequest(label) },
                )
            }
            RailPill(
                label = "Archive",
                selected = section == NoteSection.ARCHIVE && activeLabel == null,
                onClick = {
                    onSelectLabel(null)
                    onSelectSection(NoteSection.ARCHIVE)
                },
            )
            RailPill(
                label = "Trash",
                selected = section == NoteSection.TRASH && activeLabel == null,
                onClick = {
                    onSelectLabel(null)
                    onSelectSection(NoteSection.TRASH)
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RailPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(36.dp)
            .bouncyPress(interaction, pressedScale = 0.90f)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick?.let { action ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                },
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingCommandDock(
    onOpenSearch: () -> Unit,
    onCreateNote: () -> Unit,
    onCreateChecklist: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoteItPalette.current
    Surface(
        modifier = modifier.height(60.dp),
        shape = CircleShape,
        color = palette.dockBg,
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Open menu and theme",
                    tint = palette.dockFg.copy(alpha = 0.85f),
                )
            }
            val searchInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = palette.dockFg.copy(alpha = 0.14f),
                modifier = Modifier
                    .height(44.dp)
                    .bouncyPress(searchInteraction, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .clickable(interactionSource = searchInteraction, indication = null, onClick = onOpenSearch)
                    .semantics { contentDescription = "Open search" },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = palette.dockFg,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.dockFg,
                    )
                }
            }
            IconButton(
                onClick = onCreateChecklist,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "New checklist",
                    tint = palette.dockFg,
                )
            }
            val addInteraction = remember { MutableInteractionSource() }
            Surface(
                shape = CircleShape,
                color = palette.dockAccent,
                modifier = Modifier
                    .size(44.dp)
                    .bouncyPress(addInteraction, pressedScale = 0.86f)
                    .clip(CircleShape)
                    .clickable(interactionSource = addInteraction, indication = null, onClick = onCreateNote)
                    .semantics { contentDescription = "New note" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    section: NoteSection,
    allPinned: Boolean,
    onClose: () -> Unit,
    onPin: () -> Unit,
    onColor: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Clear selection")
            }
        },
        title = {
            Text(
                text = "$count selected",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            )
        },
        actions = {
            if (section == NoteSection.TRASH) {
                IconButton(onClick = onRestore) {
                    Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore selected")
                }
                IconButton(onClick = onDeleteForever) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete forever")
                }
            } else {
                IconButton(onClick = onPin) {
                    Icon(
                        imageVector = if (allPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (allPinned) "Unpin selected" else "Pin selected",
                    )
                }
                IconButton(onClick = onColor) {
                    Icon(Icons.Outlined.Palette, contentDescription = "Change color")
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = if (section == NoteSection.ARCHIVE) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        contentDescription = if (section == NoteSection.ARCHIVE) "Unarchive selected" else "Archive selected",
                    )
                }
                IconButton(onClick = onTrash) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Move to trash")
                }
            }
        },
    )
}

@Composable
private fun EmptySectionState(
    section: NoteSection,
    activeLabel: String?,
    onCreateNote: () -> Unit,
    onCreateChecklist: () -> Unit,
) {
    val (icon, title, subtitle) = when {
        activeLabel != null -> Triple(
            Icons.AutoMirrored.Outlined.Label,
            "Nothing tagged \"$activeLabel\"",
            "Assign this label inside any note to collect it here.",
        )
        section == NoteSection.ARCHIVE -> Triple(
            Icons.Outlined.Archive,
            "Archive is quiet",
            "Archived notes remain fully searchable.",
        )
        section == NoteSection.TRASH -> Triple(
            Icons.Outlined.Delete,
            "Trash is clear",
            "Deleted notes rest here until you remove them forever.",
        )
        else -> Triple(
            Icons.Outlined.EditNote,
            "Blank canvas",
            "Start a note or an unlimited checklist from the dock below.",
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (section == NoteSection.NOTES && activeLabel == null) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onCreateNote) { Text("New note") }
                TextButton(onClick = onCreateChecklist) { Text("New list") }
            }
        }
    }
}

@Composable
fun ColorPickerRow(
    selected: NoteColor,
    onPick: (NoteColor) -> Unit,
    title: String = "Surface tone",
    selectedTheme: NoteTheme? = null,
    onPickTheme: ((NoteTheme) -> Unit)? = null,
) {
    val isDark = LocalNoteItPalette.current.isDark
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            NoteColor.entries.forEach { color ->
                val isCurrent = color == selected
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.RadioButton) { onPick(color) }
                        .semantics { contentDescription = "${color.label} color" },
                    shape = CircleShape,
                    color = color.swatchColor(isDark),
                    border = if (isCurrent) {
                        BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    },
                ) {}
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = selected.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (selectedTheme != null && onPickTheme != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Graphic theme",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val thumbBg = selected.surfaceColor(isDark, MaterialTheme.colorScheme.surfaceContainerLow)
                val thumbAccent = selected.accentColor(isDark)
                NoteTheme.entries.forEach { theme ->
                    val isCurrentTheme = theme == selectedTheme
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier
                                .size(width = 74.dp, height = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.RadioButton) { onPickTheme(theme) }
                                .semantics { contentDescription = "${theme.label} theme" },
                            shape = RoundedCornerShape(14.dp),
                            color = thumbBg,
                            border = if (isCurrentTheme) {
                                BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                        ) {
                            if (theme != NoteTheme.NONE) {
                                ThemedGraphicBackdrop(
                                    theme = theme,
                                    accent = thumbAccent,
                                    ink = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isCurrentTheme) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
