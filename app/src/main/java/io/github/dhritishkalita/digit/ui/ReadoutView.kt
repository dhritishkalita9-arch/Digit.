package io.github.dhritishkalita.digit.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhritishkalita.digit.data.DigitMaterial

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReadoutView(
    material: DigitMaterial,
    expression: String,
    cursor: Int,
    justEvaluated: Boolean,
    livePreview: String,
    isLivePreviewError: Boolean,
    livePreviewEnabled: Boolean,
    memoryValue: String?,
    errorBanner: String?,
    onCursorChange: (Int) -> Unit,
    onCopy: () -> Unit,
    onPromotePreview: () -> Unit,
    onMemoryPeek: () -> Unit,
    onMemoryClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val onBg = material.primaryText
    val opHighlight = material.operatorColor.let { col ->
        val lum = col.red * 0.299f + col.green * 0.587f + col.blue * 0.114f
        if (!material.isDarkBackdrop && lum > 0.78f) onBg.copy(alpha = 0.72f) else col
    }
    val errColor = Color(0xFFFF5C72)

    val scroll = rememberScrollState()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    LaunchedEffect(expression, cursor, layout) {
        val l = layout ?: return@LaunchedEffect
        if (expression.isEmpty()) {
            scroll.animateScrollTo(0)
            return@LaunchedEffect
        }
        val safeCursor = cursor.coerceIn(0, expression.length)
        val rect = l.getCursorRect(safeCursor)
        val target = when {
            safeCursor >= expression.length -> scroll.maxValue
            safeCursor == 0 -> 0
            else -> (rect.left.toInt() - 60).coerceIn(0, scroll.maxValue)
        }
        scroll.animateScrollTo(target)
    }

    val caretAlpha by rememberInfiniteTransition(label = "caret").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(560, easing = LinearEasing), RepeatMode.Reverse),
        label = "caretAlpha"
    )
    val styled = remember(expression, onBg, opHighlight) {
        buildAnnotatedString {
            append(expression)
            for (i in expression.indices) {
                val c = if (expression[i] in setOf('+', '−', '-', '×', '*', '÷', '/', '^')) opHighlight else onBg
                addStyle(SpanStyle(color = c), i, i + 1)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = errorBanner != null,
            enter = fadeIn(tween(200)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 }
        ) {
            if (errorBanner != null) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(errColor.copy(alpha = if (material.isDarkBackdrop) 0.24f else 0.16f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = errorBanner,
                        fontFamily = DigitFonts.Mono,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = if (material.isDarkBackdrop) Color(0xFFFFB2BC) else Color(0xFF8C1428),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.horizontalScroll(scroll),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (expression.isEmpty()) AnnotatedString(" ", SpanStyle(color = Color.Transparent)) else styled,
                    style = TextStyle(
                        fontFamily = DigitFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 0.2.sp,
                        color = onBg.copy(alpha = if (justEvaluated) 0.74f else 0.94f)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { layout = it },
                    modifier = Modifier
                        .semantics { contentDescription = if (expression.isEmpty()) "Expression empty" else "Expression $expression" }
                        .pointerInput(expression) {
                            detectTapGestures(
                                onTap = { off ->
                                    layout?.let { onCursorChange(it.getOffsetForPosition(off).coerceIn(0, expression.length)) }
                                },
                                onLongPress = { onCopy() }
                            )
                        }
                        .drawWithContent {
                            drawContent()
                            val l = layout
                            if (l != null && expression.isNotEmpty() && !justEvaluated) {
                                val r = l.getCursorRect(cursor.coerceIn(0, expression.length))
                                drawLine(onBg.copy(alpha = caretAlpha * 0.72f), Offset(r.left, r.top + 3f), Offset(r.left, r.bottom - 3f), 2.dp.toPx())
                            }
                        }
                )
            }
        }

        if ((livePreviewEnabled && livePreview.isNotEmpty() && !justEvaluated) || memoryValue != null) {
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (livePreviewEnabled && livePreview.isNotEmpty() && !justEvaluated) {
                    Text(
                        text = "= $livePreview",
                        fontFamily = DigitFonts.Mono,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = if (isLivePreviewError) errColor else onBg.copy(alpha = 0.74f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = !isLivePreviewError) { onPromotePreview() }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                if (memoryValue != null) {
                    Text(
                        text = "M",
                        fontFamily = DigitFonts.Mono,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        color = onBg.copy(alpha = 0.90f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(onBg.copy(alpha = 0.16f))
                            .combinedClickable(
                                onClick = onMemoryPeek,
                                onLongClick = onMemoryClear
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
