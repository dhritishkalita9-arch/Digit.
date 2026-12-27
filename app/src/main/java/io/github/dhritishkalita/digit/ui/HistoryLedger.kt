package io.github.dhritishkalita.digit.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhritishkalita.digit.R
import io.github.dhritishkalita.digit.data.DigitMaterial
import io.github.dhritishkalita.digit.data.HistoryItem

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
    onRestoreExpr: (HistoryItem) -> Unit,
    onInsertResult: (HistoryItem) -> Unit,
    onCopyResult: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = material.isDarkBackdrop
    val bg = if (isDark) Color(0xFF101218) else Color(0xFFF7F6F3)
    val cardBg = if (isDark) Color(0xFF1C202A) else Color(0xFFECEAE4)
    val primary = if (isDark) Color(0xFFF3F6FB) else Color(0xFF1A1C22)
    val secondary = primary.copy(alpha = 0.62f)
    val accent = material.operatorColor.let { col ->
        val lum = col.red * 0.299f + col.green * 0.587f + col.blue * 0.114f
        if (!isDark && lum > 0.72f) material.equalsColor else col
    }
    val pinned = items.filter { it.pinned }
    val recent = items.filterNot { it.pinned }

    Column(modifier = modifier.fillMaxSize().background(bg).safeDrawingPadding().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.history_title), fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (recent.isNotEmpty()) {
                    Text(
                        stringResource(R.string.clear_unpinned),
                        fontFamily = DigitFonts.Mono,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = accent,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(accent.copy(alpha = 0.14f))
                            .clickable { onClearUnpinned() }.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (showCloseButton) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(999.dp)).background(cardBg).clickable { onClose() }, contentAlignment = Alignment.Center) {
                        Icon(CalcIcons.Close, contentDescription = "Close history", tint = primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.history_empty), fontFamily = DigitFonts.Body, fontSize = 14.sp, color = secondary, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pinned.isNotEmpty()) {
                    item(key = "hdr_p") {
                        Text(stringResource(R.string.pinned_label).uppercase(), fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, letterSpacing = 1.4.sp, color = accent)
                    }
                    items(pinned, key = { "p_${it.id}" }) { row ->
                        HistoryRow(row, cardBg, primary, secondary, accent, onTogglePin, onDelete, onRestoreExpr, onInsertResult, onCopyResult)
                    }
                }
                if (recent.isNotEmpty()) {
                    item(key = "hdr_r") {
                        Text(stringResource(R.string.recent_label).uppercase(), fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, letterSpacing = 1.4.sp, color = secondary)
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
                                val swiping = ds.dismissDirection != SwipeToDismissBoxValue.Settled
                                Box(
                                    Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                        .background(if (swiping) Color(0xFFD64550).copy(alpha = 0.28f) else Color.Transparent)
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) { if (swiping) Icon(CalcIcons.Trash, contentDescription = null, tint = Color(0xFFFF5C6C), modifier = Modifier.size(18.dp)) }
                            },
                            content = { HistoryRow(row, cardBg, primary, secondary, accent, onTogglePin, onDelete, onRestoreExpr, onInsertResult, onCopyResult) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: HistoryItem, bg: Color, primary: Color, secondary: Color, accent: Color,
    onTogglePin: (Long) -> Unit, onDelete: (Long) -> Unit,
    onRestoreExpr: (HistoryItem) -> Unit, onInsertResult: (HistoryItem) -> Unit, onCopyResult: (HistoryItem) -> Unit
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(item.expression, fontFamily = DigitFonts.Mono, fontSize = 13.sp, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).clickable { onRestoreExpr(item) })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (item.pinned) CalcIcons.PinFilled else CalcIcons.Pin, contentDescription = "Pin", tint = if (item.pinned) accent else secondary, modifier = Modifier.size(19.dp).clickable { onTogglePin(item.id) })
                Icon(CalcIcons.Copy, contentDescription = "Copy", tint = secondary, modifier = Modifier.size(19.dp).clickable { onCopyResult(item) })
                Icon(CalcIcons.Trash, contentDescription = "Delete", tint = secondary.copy(alpha = 0.72f), modifier = Modifier.size(19.dp).clickable { onDelete(item.id) })
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("= ${item.result}", fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().clickable { onInsertResult(item) })
    }
}
