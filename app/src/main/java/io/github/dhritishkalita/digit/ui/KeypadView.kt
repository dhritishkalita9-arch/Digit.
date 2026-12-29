package io.github.dhritishkalita.digit.ui

import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhritishkalita.digit.data.DigitMaterial
import io.github.dhritishkalita.digit.engine.AngleUnit
import kotlin.math.abs

@Composable
fun KeypadView(
    material: DigitMaterial,
    angleUnit: AngleUnit,
    floatingMode: Boolean,
    scientificExpanded: Boolean,
    trayTab: TrayTab,
    hasMemory: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    compactHeight: Boolean = false,
    onDigit: (String, View) -> Unit,
    onDecimal: (View) -> Unit,
    onOperator: (String, View) -> Unit,
    onPercent: (View) -> Unit,
    onSmartParen: (View) -> Unit,
    onNegate: (View) -> Unit,
    onInsertToken: (String, View) -> Unit,
    onQuickAction: (String, View) -> Unit,
    onBackspace: (View) -> Unit,
    onClear: (View) -> Unit,
    onClearHistory: (View) -> Unit,
    onEquals: (View) -> Unit,
    onUndo: (View) -> Unit,
    onRedo: (View) -> Unit,
    onCopy: (View) -> Unit,
    onPaste: (View) -> Unit,
    onMemoryAdd: (View) -> Unit,
    onMemoryRecall: (View) -> Unit,
    onToggleAngle: (View) -> Unit,
    onToggleScientific: (View) -> Unit,
    onSelectTrayTab: (TrayTab, View) -> Unit,
    onCycleMaterial: (Int, View) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = material.isDarkBackdrop
    val keyH: Dp = if (compactHeight) 42.dp else 56.dp
    val sciH: Dp = if (compactHeight) 31.dp else 36.dp
    val gap: Dp = if (compactHeight) 4.dp else 6.dp

    val tileBg = if (isDark) Color.White.copy(alpha = 0.085f) else Color.Black.copy(alpha = 0.065f)
    val tileBorder = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.09f)
    val sciBg = if (isDark) Color.White.copy(alpha = 0.095f) else Color.Black.copy(alpha = 0.075f)
    val accent = material.equalsColor.let { eq ->
        if (!isDark && eq.luminance() > 0.72f) material.primaryText
        else if (isDark && eq.luminance() < 0.22f) material.operatorColor
        else eq
    }
    val onAccent = if (accent.luminance() > 0.52f) Color(0xFF14151A) else Color.White

    val keyBg = if (floatingMode) Color.Transparent else tileBg
    val keyBorder = if (floatingMode) Color.Transparent else tileBorder
    val opBg = if (floatingMode) Color.Transparent else {
        if (!isDark && material.operatorColor.luminance() > 0.75f) Color.Black.copy(alpha = 0.15f)
        else material.operatorColor.copy(alpha = 0.19f)
    }
    val opFg = if (!floatingMode && !isDark && material.operatorColor.luminance() > 0.75f) {
        Color(0xFF222226)
    } else material.operatorColor
    val eqBg = if (floatingMode) Color.Transparent else material.equalsColor
    val eqFg = if (floatingMode) material.equalsColor else {
        if (material.equalsColor.luminance() > 0.55f) Color(0xFF141418) else Color.White
    }

    // Animated double-chevron spring state
    val chevronSpread by animateDpAsState(
        targetValue = if (scientificExpanded) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 560f),
        label = "chevSpread"
    )
    val chevronFlip by animateFloatAsState(
        targetValue = if (scientificExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 520f),
        label = "chevFlip"
    )

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = if (compactHeight) 4.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal floating left-aligned double-chevron pill above C (tap or swipe up/down for tray, left/right to cycle 3D themes!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (compactHeight) 2.dp else 5.dp)
                .pointerInput(scientificExpanded) {
                    detectDragGestures(
                        onDragStart = { dragX = 0f; dragY = 0f },
                        onDragEnd = {
                            if (abs(dragY) > abs(dragX) && abs(dragY) > 28f) {
                                if (dragY < -28f && !scientificExpanded) onToggleScientific(view)
                                else if (dragY > 28f && scientificExpanded) onToggleScientific(view)
                            } else if (abs(dragX) > 48f) {
                                onCycleMaterial(if (dragX < 0f) 1 else -1, view)
                            }
                            dragX = 0f; dragY = 0f
                        },
                        onDrag = { _, amount ->
                            dragX += amount.x
                            dragY += amount.y
                        }
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (scientificExpanded) accent.copy(alpha = 0.16f) else material.primaryText.copy(alpha = 0.06f))
                    .border(
                        1.dp,
                        if (scientificExpanded) accent.copy(alpha = 0.45f) else material.primaryText.copy(alpha = 0.10f),
                        RoundedCornerShape(999.dp)
                    )
                    .clickable { onToggleScientific(view) }
                    .padding(horizontal = 11.dp, vertical = 5.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = if (scientificExpanded) "Hide extra tools" else "Show scientific and quick tools"
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(width = 14.dp, height = 18.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            CalcIcons.ChevronUp,
                            contentDescription = null,
                            tint = if (scientificExpanded) accent else material.primaryText.copy(alpha = 0.72f),
                            modifier = Modifier
                                .size(12.dp)
                                .offset(y = (-4).dp - chevronSpread * 0.25f)
                                .graphicsLayer { rotationZ = chevronFlip }
                        )
                        Icon(
                            CalcIcons.ChevronDown,
                            contentDescription = null,
                            tint = if (scientificExpanded) accent else material.primaryText.copy(alpha = 0.72f),
                            modifier = Modifier
                                .size(12.dp)
                                .offset(y = 4.dp + chevronSpread * 0.25f)
                                .graphicsLayer { rotationZ = chevronFlip }
                        )
                    }
                    if (scientificExpanded) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                    }
                }
            }

            if (angleUnit == AngleUnit.RAD && (!scientificExpanded || trayTab != TrayTab.SCI)) {
                Text(
                    text = angleUnit.name,
                    fontFamily = DigitFonts.Mono,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = if (angleUnit == AngleUnit.RAD) onAccent else material.primaryText.copy(alpha = 0.74f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (angleUnit == AngleUnit.RAD) accent else material.primaryText.copy(alpha = 0.08f))
                        .clickable { onToggleAngle(view) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            if (scientificExpanded) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(material.primaryText.copy(alpha = 0.07f))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TrayTab.entries.forEach { tab ->
                        val active = tab == trayTab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) accent else Color.Transparent)
                                .clickable { onSelectTrayTab(tab, view) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab.label,
                                fontFamily = DigitFonts.Mono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.7.sp,
                                color = if (active) onAccent else material.primaryText.copy(alpha = 0.62f)
                            )
                        }
                    }
                }
            }
        }

        // Smooth expandable SCI / EDIT / QUICK tray
        AnimatedVisibility(
            visible = scientificExpanded,
            enter = expandVertically(spring(dampingRatio = 0.72f, stiffness = 420f)) + fadeIn(),
            exit = shrinkVertically(spring(dampingRatio = 0.82f, stiffness = 460f)) + fadeOut()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (trayTab) {
                    TrayTab.SCI -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolChip(angleUnit.name, accent, sciBg, sciH, Modifier.weight(1f)) { onToggleAngle(view) }
                            ToolChip("sin", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("sin(", view) }
                            ToolChip("cos", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("cos(", view) }
                            ToolChip("tan", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("tan(", view) }
                            ToolChip("ln", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("ln(", view) }
                            ToolChip("log", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("log(", view) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolChip("√", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("√(", view) }
                            ToolChip("π", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("π", view) }
                            ToolChip("e", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("e", view) }
                            ToolChip("^", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onOperator("^", view) }
                            ToolChip("( )", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onSmartParen(view) }
                            ToolChip("x!", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onInsertToken("!", view) }
                        }
                    }
                    TrayTab.EDIT -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolChip("Undo", if (canUndo) material.primaryText else material.primaryText.copy(alpha = 0.30f), sciBg, sciH, Modifier.weight(1f)) { if (canUndo) onUndo(view) }
                            ToolChip("Redo", if (canRedo) material.primaryText else material.primaryText.copy(alpha = 0.30f), sciBg, sciH, Modifier.weight(1f)) { if (canRedo) onRedo(view) }
                            ToolChip("Copy", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onCopy(view) }
                            ToolChip("Paste", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onPaste(view) }
                            ToolChip("M+", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onMemoryAdd(view) }
                            ToolChip("MR", if (hasMemory) accent else material.primaryText.copy(alpha = 0.45f), sciBg, sciH, Modifier.weight(1f), showDot = hasMemory, dotColor = accent) { onMemoryRecall(view) }
                        }
                    }
                    TrayTab.QUICK -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolChip("+18%", accent, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("gst18", view) }
                            ToolChip("+10%", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("tip10", view) }
                            ToolChip("+15%", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("tip15", view) }
                            ToolChip("−20%", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("disc20", view) }
                            ToolChip("−50%", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("disc50", view) }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolChip("km→mi", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("km_mi", view) }
                            ToolChip("mi→km", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("mi_km", view) }
                            ToolChip("°C→°F", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("c_f", view) }
                            ToolChip("°F→°C", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("f_c", view) }
                            ToolChip("kg→lb", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onQuickAction("kg_lb", view) }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(if (compactHeight) 2.dp else 4.dp))

        KeyRow(gap) {
            DigitKey("C", null, material.primaryText.copy(alpha = 0.84f), keyBg, keyBorder, keyH, 28.sp, "Clear", { onClear(view) }, { onClearHistory(view) }, Modifier.weight(1f))
            DigitKey("%", null, material.primaryText.copy(alpha = 0.84f), keyBg, keyBorder, keyH, 22.sp, "Percent", { onPercent(view) }, null, Modifier.weight(1f))
            DigitKey(null, CalcIcons.Backspace, material.primaryText.copy(alpha = 0.84f), keyBg, keyBorder, keyH, 22.sp, "Backspace", { onBackspace(view) }, { onClear(view) }, Modifier.weight(1f))
            DigitKey("÷", null, opFg, opBg, keyBorder, keyH, 32.sp, "Divide", { onOperator("÷", view) }, null, Modifier.weight(1f))
        }
        Spacer(Modifier.height(gap))
        KeyRow(gap) {
            DigitKey("7", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "7", { onDigit("7", view) }, null, Modifier.weight(1f))
            DigitKey("8", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "8", { onDigit("8", view) }, null, Modifier.weight(1f))
            DigitKey("9", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "9", { onDigit("9", view) }, null, Modifier.weight(1f))
            DigitKey("×", null, opFg, opBg, keyBorder, keyH, 32.sp, "Multiply", { onOperator("×", view) }, null, Modifier.weight(1f))
        }
        Spacer(Modifier.height(gap))
        KeyRow(gap) {
            DigitKey("4", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "4", { onDigit("4", view) }, null, Modifier.weight(1f))
            DigitKey("5", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "5", { onDigit("5", view) }, null, Modifier.weight(1f))
            DigitKey("6", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "6", { onDigit("6", view) }, null, Modifier.weight(1f))
            DigitKey("−", null, opFg, opBg, keyBorder, keyH, 32.sp, "Subtract", { onOperator("−", view) }, null, Modifier.weight(1f))
        }
        Spacer(Modifier.height(gap))
        KeyRow(gap) {
            DigitKey("1", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "1", { onDigit("1", view) }, null, Modifier.weight(1f))
            DigitKey("2", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "2", { onDigit("2", view) }, null, Modifier.weight(1f))
            DigitKey("3", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "3", { onDigit("3", view) }, null, Modifier.weight(1f))
            DigitKey("+", null, opFg, opBg, keyBorder, keyH, 32.sp, "Add", { onOperator("+", view) }, null, Modifier.weight(1f))
        }
        Spacer(Modifier.height(gap))
        KeyRow(gap) {
            DigitKey("0", null, material.primaryText, keyBg, keyBorder, keyH, 30.sp, "0", { onDigit("0", view) }, null, Modifier.weight(1f))
            DigitKey(".", null, material.primaryText, keyBg, keyBorder, keyH, 32.sp, "Decimal", { onDecimal(view) }, null, Modifier.weight(1f))
            DigitKey("+/−", null, material.primaryText, keyBg, keyBorder, keyH, 21.sp, "Plus minus", { onNegate(view) }, null, Modifier.weight(1f))
            DigitKey("=", null, eqFg, eqBg, Color.Transparent, keyH, 34.sp, "Equals", { onEquals(view) }, null, Modifier.weight(1f))
        }
    }
}

@Composable
private fun KeyRow(gap: Dp, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically, content = content)

@Composable
private fun ToolChip(
    label: String,
    color: Color,
    bg: Color,
    height: Dp,
    modifier: Modifier,
    showDot: Boolean = false,
    dotColor: Color = color,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, spring(dampingRatio = 0.5f, stiffness = 650f), label = "tc")
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = color, maxLines = 1)
        if (showDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DigitKey(
    label: String?, icon: ImageVector?, color: Color, bg: Color, border: Color,
    height: Dp, fontSize: TextUnit, desc: String,
    onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.84f else 1f, spring(dampingRatio = 0.42f, stiffness = 620f), label = "kc")
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier.height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (pressed) 0.65f else 1f }
            .clip(shape).background(bg).border(1.dp, border, shape)
            .semantics { role = Role.Button; contentDescription = desc }
            .combinedClickable(interactionSource = src, indication = null, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        if (label != null) {
            val isMonoOp = label in setOf("÷", "×", "−", "+", "=", "%")
            Text(
                text = label,
                fontFamily = if (isMonoOp) DigitFonts.Mono else DigitFonts.Display,
                fontWeight = if (isMonoOp) FontWeight.ExtraBold else FontWeight.Bold,
                fontSize = fontSize,
                color = color,
                letterSpacing = 0.0.sp
            )
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(25.dp))
        }
    }
}
