package io.github.dhritishkalita.digit.ui

import android.view.View
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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

@Composable
fun KeypadView(
    material: DigitMaterial,
    angleUnit: AngleUnit,
    floatingMode: Boolean,
    scientificExpanded: Boolean,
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
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = material.isDarkBackdrop
    val keyH: Dp = if (compactHeight) 42.dp else 56.dp
    val sciH: Dp = if (compactHeight) 30.dp else 34.dp
    val gap: Dp = if (compactHeight) 4.dp else 6.dp

    val tileBg = if (isDark) Color.White.copy(alpha = 0.085f) else Color.Black.copy(alpha = 0.065f)
    val tileBorder = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.09f)
    val sciBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)

    val keyBg = if (floatingMode) Color.Transparent else tileBg
    val keyBorder = if (floatingMode) Color.Transparent else tileBorder
    val opBg = if (floatingMode) Color.Transparent else {
        val lum = material.operatorColor.red * 0.299f + material.operatorColor.green * 0.587f + material.operatorColor.blue * 0.114f
        if (!isDark && lum > 0.75f) Color.Black.copy(alpha = 0.15f) else material.operatorColor.copy(alpha = 0.19f)
    }
    val opFg = {
        val col = material.operatorColor
        val lum = col.red * 0.299f + col.green * 0.587f + col.blue * 0.114f
        if (!floatingMode && !isDark && lum > 0.75f) Color(0xFF222226) else col
    }()
    val eqBg = if (floatingMode) Color.Transparent else material.equalsColor
    val eqFg = if (floatingMode) material.equalsColor else {
        if (material.equalsColor.red * 0.299f + material.equalsColor.green * 0.587f + material.equalsColor.blue * 0.114f > 0.55f)
            Color(0xFF141418) else Color.White
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .padding(horizontal = 20.dp, vertical = if (compactHeight) 4.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onToggleScientific(view) }
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = if (scientificExpanded) "Hide extra tools" else "Show scientific and edit tools"
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(if (scientificExpanded) 42.dp else 30.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(material.primaryText.copy(alpha = if (scientificExpanded) 0.45f else 0.24f))
            )
        }

        if (scientificExpanded) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolChip("Undo", if (canUndo) material.primaryText else material.primaryText.copy(alpha = 0.3f), sciBg, sciH, Modifier.weight(1f)) { if (canUndo) onUndo(view) }
                    ToolChip("Redo", if (canRedo) material.primaryText else material.primaryText.copy(alpha = 0.3f), sciBg, sciH, Modifier.weight(1f)) { if (canRedo) onRedo(view) }
                    ToolChip("Copy", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onCopy(view) }
                    ToolChip("Paste", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onPaste(view) }
                    ToolChip("M+", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onMemoryAdd(view) }
                    ToolChip("MR", material.primaryText, sciBg, sciH, Modifier.weight(1f)) { onMemoryRecall(view) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolChip(angleUnit.name, material.equalsColor, sciBg, sciH, Modifier.weight(1f)) { onToggleAngle(view) }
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
        }

        Spacer(Modifier.height(if (compactHeight) 2.dp else 6.dp))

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
private fun ToolChip(label: String, color: Color, bg: Color, height: Dp, modifier: Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, spring(dampingRatio = 0.5f, stiffness = 650f), label = "tc")
    Box(
        modifier = modifier.height(height).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(10.dp)).background(bg)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = color)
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
