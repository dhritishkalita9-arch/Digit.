package io.github.dhritishkalita.digit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhritishkalita.digit.R
import io.github.dhritishkalita.digit.data.DigitMaterial
import io.github.dhritishkalita.digit.data.HistoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HistoryPalette(
    val isLight: Boolean,
    val baseTop: Color,
    val baseBottom: Color,
    val card: Color,
    val cardBorder: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val onAccent: Color
)

private fun paletteFor(mat: DigitMaterial): HistoryPalette {
    val isLight = mat.isLightBackdrop
    val accent = mat.equalsColor.let { eq ->
        if (isLight && eq.luminance() > 0.72f) mat.primaryText
        else if (!isLight && eq.luminance() < 0.22f) mat.operatorColor
        else eq
    }
    val onAccent = if (accent.luminance() > 0.52f) Color(0xFF14151A) else Color.White
    return when (mat.shaderMode) {
        1 -> HistoryPalette( // Solar Amber — warm honey-amber workshop tape
            isLight = true,
            baseTop = Color(0xFFFFB812),
            baseBottom = Color(0xFFF39D00),
            card = Color(0x33FFFFFF),
            cardBorder = Color(0x40472C00),
            primary = Color(0xFF1D1A14),
            secondary = Color(0xFF4F3B0B),
            accent = Color(0xFFFF2436),
            onAccent = Color.White
        )
        17 -> HistoryPalette( // Aurora — deep twilight with mint & violet glow
            isLight = false,
            baseTop = Color(0xFF070A18),
            baseBottom = Color(0xFF12183A),
            card = Color(0x1EFFFFFF),
            cardBorder = Color(0x3856F5C8),
            primary = Color(0xFFEEFDFF),
            secondary = Color(0xFFA0BADF),
            accent = Color(0xFF56F5C8),
            onAccent = Color(0xFF07131A)
        )
        16 -> HistoryPalette( // Blueprint — cyanotype drafting sheet
            isLight = false,
            baseTop = Color(0xFF071E4C),
            baseBottom = Color(0xFF0D2E6B),
            card = Color(0x208AC8FF),
            cardBorder = Color(0x558AC8FF),
            primary = Color(0xFFF0F8FF),
            secondary = Color(0xFFA3CBFA),
            accent = Color(0xFF6CE5FF),
            onAccent = Color(0xFF071E4C)
        )
        18 -> HistoryPalette( // Volt — OLED black + electric lime edges
            isLight = false,
            baseTop = Color(0xFF000000),
            baseBottom = Color(0xFF0C1006),
            card = Color(0xFF11150C),
            cardBorder = Color(0x4AC6F135),
            primary = Color(0xFFF4F7EC),
            secondary = Color(0xFF9EA98E),
            accent = Color(0xFFC6F135),
            onAccent = Color(0xFF0A0D04)
        )
        11 -> HistoryPalette( // Cyber — midnight neon grid
            isLight = false,
            baseTop = Color(0xFF050712),
            baseBottom = Color(0xFF111731),
            card = Color(0x2200F5D4),
            cardBorder = Color(0x44FF2A85),
            primary = Color(0xFFE7FAFF),
            secondary = Color(0xFF90A7D4),
            accent = Color(0xFF00F5D4),
            onAccent = Color(0xFF041214)
        )
        else -> {
            val top = if (isLight) lerp(mat.backgroundColor, Color.White, 0.22f) else lerp(mat.backgroundColor, Color.Black, 0.16f)
            val bot = if (isLight) lerp(mat.backgroundColor, mat.previewAccent, 0.14f) else lerp(mat.backgroundColor, mat.previewAccent, 0.16f)
            val card = if (isLight) Color.White.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.085f)
            val border = if (isLight) mat.primaryText.copy(alpha = 0.12f) else accent.copy(alpha = 0.26f)
            HistoryPalette(
                isLight = isLight,
                baseTop = top,
                baseBottom = bot,
                card = card,
                cardBorder = border,
                primary = mat.primaryText,
                secondary = mat.secondaryText,
                accent = accent,
                onAccent = onAccent
            )
        }
    }
}

fun historyUsesLightStatusBar(material: DigitMaterial): Boolean = paletteFor(material).isLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryLedger(
    material: DigitMaterial,
    items: List<HistoryItem>,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onTogglePin: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClearUnpinned: () -> Unit,
    onCopyTape: (List<HistoryItem>) -> Unit,
    onRestoreExpr: (HistoryItem) -> Unit,
    onInsertResult: (HistoryItem) -> Unit,
    onCopyResult: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = remember(material.id) { paletteFor(material) }
    var filterPinnedOnly by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(items, filterPinnedOnly, query) {
        val base = if (filterPinnedOnly) items.filter { it.pinned } else items
        val q = query.trim()
        if (q.isEmpty()) base else base.filter {
            it.expression.contains(q, ignoreCase = true) || it.result.contains(q, ignoreCase = true)
        }
    }
    val pinned = filtered.filter { it.pinned }
    val recent = filtered.filterNot { it.pinned }
    val totalPinned = items.count { it.pinned }

    Box(modifier = modifier.fillMaxSize()) {
        // Dynamic shader-inspired theme surface!
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawRect(Brush.verticalGradient(listOf(pal.baseTop, pal.baseBottom)))
            when (material.shaderMode) {
                17 -> { // Aurora soft radial glows (zero hard circle edges)
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color(0x422EF2B8), Color.Transparent),
                            center = Offset(w * 0.14f, h * 0.18f),
                            radius = w * 1.15f
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color(0x3A9A56FF), Color.Transparent),
                            center = Offset(w * 0.90f, h * 0.72f),
                            radius = w * 1.15f
                        )
                    )
                }
                16 -> { // Blueprint drafting grid
                    val step = 52f
                    var x = 0f
                    while (x <= w) { drawLine(Color(0x208AC8FF), Offset(x, 0f), Offset(x, h), 1f); x += step }
                    var y = 0f
                    while (y <= h) { drawLine(Color(0x208AC8FF), Offset(0f, y), Offset(w, y), 1f); y += step }
                }
                11 -> { // Cyber faint scan grid + soft magenta bloom
                    val step = 64f
                    var x = 0f
                    while (x <= w) { drawLine(Color(0x1600F5D4), Offset(x, 0f), Offset(x, h), 1f); x += step }
                    var y = 0f
                    while (y <= h) { drawLine(Color(0x1200F5D4), Offset(0f, y), Offset(w, y), 1f); y += step }
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color(0x30FF2A85), Color.Transparent),
                            center = Offset(w * 0.88f, h * 0.12f),
                            radius = w * 0.95f
                        )
                    )
                }
                4 -> { // Crosshatch subtle ink diagonals
                    var k = -h
                    while (k < w + h) { drawLine(Color(0x101E1E20), Offset(k, 0f), Offset(k + h * 0.4f, h), 1f); k += 44f }
                }
                1 -> { // Solar Amber warm studio spotlight
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color(0x30FFF2A8), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.18f),
                            radius = w * 1.1f
                        )
                    )
                }
                else -> {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(material.previewAccent.copy(alpha = if (pal.isLight) 0.14f else 0.22f), Color.Transparent),
                            center = Offset(w * 0.82f, h * 0.16f),
                            radius = w * 1.1f
                        )
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        stringResource(R.string.history_title),
                        fontFamily = DigitFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        color = pal.primary
                    )
                    Text(
                        "${items.size} entries" + if (totalPinned > 0) " · $totalPinned pinned" else "",
                        fontFamily = DigitFonts.Mono,
                        fontSize = 10.5.sp,
                        color = pal.secondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (filtered.isNotEmpty()) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(pal.card).border(1.dp, pal.cardBorder, CircleShape)
                                .clickable { onCopyTape(filtered) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(CalcIcons.Copy, contentDescription = "Copy tape", tint = pal.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (items.any { !it.pinned }) {
                        Text(
                            stringResource(R.string.clear_unpinned),
                            fontFamily = DigitFonts.Mono,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = pal.onAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(pal.accent)
                                .clickable { onClearUnpinned() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    if (showCloseButton) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(pal.card).border(1.dp, pal.cardBorder, CircleShape)
                                .clickable { onClose() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(CalcIcons.Close, contentDescription = "Close history", tint = pal.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (items.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip("All", !filterPinnedOnly, pal) { filterPinnedOnly = false }
                    FilterChip("Pinned", filterPinnedOnly, pal) { filterPinnedOnly = true }
                    if (items.size > 5) {
                        Row(
                            Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(pal.card)
                                .border(1.dp, pal.cardBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(CalcIcons.Search, contentDescription = null, tint = pal.secondary, modifier = Modifier.size(13.dp))
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text("Search…", fontFamily = DigitFonts.Mono, fontSize = 11.sp, color = pal.secondary.copy(alpha = 0.72f))
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontFamily = DigitFonts.Mono, fontSize = 11.5.sp, color = pal.primary),
                                    cursorBrush = SolidColor(pal.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (query.isNotEmpty()) {
                                Icon(
                                    CalcIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = pal.secondary,
                                    modifier = Modifier.size(13.dp).clickable { query = "" }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        when {
                            items.isEmpty() -> stringResource(R.string.history_empty)
                            query.isNotBlank() -> "No matches for \"$query\"."
                            else -> "No pinned calculations yet."
                        },
                        fontFamily = DigitFonts.Body,
                        fontSize = 13.5.sp,
                        color = pal.secondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pinned.isNotEmpty()) {
                        item(key = "hdr_p") {
                            Text(
                                stringResource(R.string.pinned_label).uppercase(),
                                fontFamily = DigitFonts.Mono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = pal.accent
                            )
                        }
                        items(pinned, key = { "p_${it.id}" }) { row ->
                            HistoryRow(row, pal, true, onTogglePin, onDelete, onRestoreExpr, onInsertResult, onCopyResult)
                        }
                    }
                    if (recent.isNotEmpty()) {
                        item(key = "hdr_r") {
                            Text(
                                stringResource(R.string.recent_label).uppercase(),
                                fontFamily = DigitFonts.Mono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = pal.secondary
                            )
                        }
                        items(recent, key = { "r_${it.id}" }) { row ->
                            val ds = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value != SwipeToDismissBoxValue.Settled) {
                                        onDelete(row.id)
                                        true
                                    } else false
                                }
                            )
                            SwipeToDismissBox(
                                state = ds,
                                backgroundContent = {
                                    val dir = ds.dismissDirection
                                    val swiping = dir != SwipeToDismissBoxValue.Settled
                                    val align = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                    Box(
                                        Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                            .background(if (swiping) pal.accent.copy(alpha = 0.25f) else Color.Transparent)
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = align
                                    ) {
                                        if (swiping) Icon(CalcIcons.Trash, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                                    }
                                },
                                content = { HistoryRow(row, pal, false, onTogglePin, onDelete, onRestoreExpr, onInsertResult, onCopyResult) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, pal: HistoryPalette, onClick: () -> Unit) {
    Box(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) pal.accent else pal.card)
            .border(1.dp, if (selected) Color.Transparent else pal.cardBorder, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = DigitFonts.Mono,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = if (selected) pal.onAccent else pal.primary.copy(alpha = 0.80f)
        )
    }
}

@Composable
private fun HistoryRow(
    item: HistoryItem,
    pal: HistoryPalette,
    isPinned: Boolean,
    onTogglePin: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onRestoreExpr: (HistoryItem) -> Unit,
    onInsertResult: (HistoryItem) -> Unit,
    onCopyResult: (HistoryItem) -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, if (isPinned) pal.accent.copy(alpha = 0.55f) else pal.cardBorder, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPinned) {
            Box(Modifier.width(4.dp).height(64.dp).background(pal.accent))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable { onRestoreExpr(item) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        item.expression,
                        fontFamily = DigitFonts.Mono,
                        fontSize = 12.5.sp,
                        color = pal.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        formatRelTime(item.timestampMs),
                        fontFamily = DigitFonts.Mono,
                        fontSize = 9.5.sp,
                        color = pal.secondary.copy(alpha = 0.65f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(if (item.pinned) CalcIcons.PinFilled else CalcIcons.Pin, contentDescription = "Pin", tint = if (item.pinned) pal.accent else pal.secondary, modifier = Modifier.size(18.dp).clickable { onTogglePin(item.id) })
                    Icon(CalcIcons.Copy, contentDescription = "Copy", tint = pal.secondary, modifier = Modifier.size(18.dp).clickable { onCopyResult(item) })
                    Icon(CalcIcons.Trash, contentDescription = "Delete", tint = pal.secondary.copy(alpha = 0.72f), modifier = Modifier.size(18.dp).clickable { onDelete(item.id) })
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "= ${item.result}",
                fontFamily = DigitFonts.Mono,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = if (isPinned) pal.accent else pal.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clickable { onInsertResult(item) }
            )
        }
    }
}

private fun formatRelTime(ts: Long): String {
    if (ts <= 0L) return ""
    val diff = (System.currentTimeMillis() - ts).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "now"
        diff < 3_600_000L -> "${diff / 60_000L}m"
        diff < 86_400_000L -> "${diff / 3_600_000L}h"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ts))
    }
}
