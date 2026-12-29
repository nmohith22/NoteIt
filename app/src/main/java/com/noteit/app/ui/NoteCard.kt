package com.noteit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noteit.app.data.Note
import com.noteit.app.data.NoteColor
import com.noteit.app.data.TextRangeMatch
import com.noteit.app.ui.theme.LocalCheckboxStyle
import com.noteit.app.ui.theme.LocalNoteItPalette
import com.noteit.app.ui.theme.accentColor
import com.noteit.app.ui.theme.inkAccentColor
import com.noteit.app.ui.theme.surfaceColor

fun buildHighlightedText(
    text: String,
    ranges: List<TextRangeMatch>,
    highlightBg: androidx.compose.ui.graphics.Color,
    highlightFg: androidx.compose.ui.graphics.Color,
): AnnotatedString {
    if (ranges.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            val start = range.start.coerceIn(0, text.length)
            val end = range.endExclusive.coerceIn(start, text.length)
            if (end > start) {
                addStyle(
                    SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    start = start,
                    end = end,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    note: Note,
    isSelected: Boolean,
    isFeatured: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoteItPalette.current
    val bgColor = note.color.surfaceColor(
        isDark = palette.isDark,
        defaultSurface = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
    val accent = note.color.accentColor(isDark = palette.isDark)
    val textAccent = note.color.inkAccentColor(isDark = palette.isDark)
    val shape = sculpturalShape(note.id, compact = !isFeatured)
    val border = when {
        isSelected -> BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
        note.color == NoteColor.DEFAULT -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
        else -> null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = bgColor,
        border = border,
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            NoteGeometryBackdrop(
                seed = note.id,
                accent = accent,
                ink = MaterialTheme.colorScheme.onSurface,
                theme = note.theme,
                modifier = Modifier.matchParentSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isFeatured) 20.dp else 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    if (note.isChecklist) {
                        val activeCount = note.activeItems.count { it.text.isNotBlank() }
                        val checkedCount = note.checkedItems.count { it.text.isNotBlank() }
                        Text(
                            text = "${activeCount + checkedCount}",
                            style = (if (isFeatured) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge)
                                .copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.5).sp,
                                    fontFeatureSettings = "tnum",
                                ),
                            color = textAccent,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (note.title.isNotBlank()) {
                            Text(
                                text = note.title,
                                style = (if (isFeatured) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium)
                                    .copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp,
                                    ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (note.isChecklist) {
                            val active = note.activeItems.count { it.text.isNotBlank() }
                            val checked = note.checkedItems.count { it.text.isNotBlank() }
                            Text(
                                text = "$active open · $checked done",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            )
                        }
                    }
                    if (note.isPinned) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                if (note.isChecklist) {
                    val active = note.activeItems.filter { it.text.isNotBlank() }
                    val checked = note.checkedItems.filter { it.text.isNotBlank() }
                    Spacer(Modifier.height(10.dp))
                    RatioBar(
                        active = active.size,
                        checked = checked.size,
                        activeColor = accent,
                        checkedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        height = if (isFeatured) 7.dp else 5.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                    val previewLimit = if (isFeatured) 3 else 4
                    val checkboxStyle = LocalCheckboxStyle.current
                    active.take(previewLimit).forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(vertical = 2.5.dp)
                                .padding(start = (item.indentLevel.coerceIn(0, com.noteit.app.data.NoteItem.MAX_INDENT_LEVEL) * 12).dp),
                        ) {
                            CheckboxGlyph(
                                style = checkboxStyle,
                                checked = false,
                                fill = androidx.compose.ui.graphics.Color.Transparent,
                                activeColor = accent,
                                uncheckedStroke = accent,
                                checkColor = androidx.compose.ui.graphics.Color.White,
                                glyphSize = 12.dp,
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (active.isEmpty() && checked.isNotEmpty()) {
                        checked.take(2).forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 2.dp),
                            ) {
                                CheckboxGlyph(
                                    style = checkboxStyle,
                                    checked = true,
                                    fill = accent.copy(alpha = 0.72f),
                                    activeColor = accent.copy(alpha = 0.72f),
                                    uncheckedStroke = accent,
                                    checkColor = if (palette.isDark) androidx.compose.ui.graphics.Color(0xFF101014) else androidx.compose.ui.graphics.Color.White,
                                    glyphSize = 12.dp,
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = TextDecoration.LineThrough,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (active.size > previewLimit) {
                        Text(
                            text = "+${active.size - previewLimit} more",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = textAccent,
                            modifier = Modifier.padding(top = 4.dp, start = 18.dp),
                        )
                    }
                } else if (note.body.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = note.body.take(500),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                        maxLines = if (isFeatured) 8 else 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (note.labels.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        note.labels.take(3).forEach { label ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                            ) {
                                Text(
                                    text = label.lowercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
