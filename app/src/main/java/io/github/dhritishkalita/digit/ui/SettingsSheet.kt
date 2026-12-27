package io.github.dhritishkalita.digit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dhritishkalita.digit.R
import io.github.dhritishkalita.digit.data.DigitMaterial
import io.github.dhritishkalita.digit.haptics.HapticStrength

@Composable
fun SettingsSheet(
    uiState: DigitUiState,
    onClose: () -> Unit,
    onSelectMaterial: (String) -> Unit,
    onToggleFloating: (Boolean) -> Unit,
    onToggleParallax: (Boolean) -> Unit,
    onToggleLivePreview: (Boolean) -> Unit,
    onToggleScientific: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectHapticStrength: (HapticStrength, android.view.View) -> Unit,
    onSelectIcon: (String) -> Unit,
    onSaveRepo: (String) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onCopyDiagnostics: () -> Unit
) {
    val view = LocalView.current
    val mat = uiState.currentMaterial
    val bg = Color(0xFF0B0C10)
    val cardBg = Color.White.copy(alpha = 0.065f)
    val border = Color.White.copy(alpha = 0.10f)
    val textPrimary = Color(0xFFF6F7FB)
    val textSecondary = textPrimary.copy(alpha = 0.62f)
    val accent = mat.operatorColor.let {
        val lum = it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f
        when {
            lum < 0.22f -> Color(0xFFFFB200)
            lum > 0.90f -> mat.equalsColor.takeIf { eq ->
                val eLum = eq.red * 0.299f + eq.green * 0.587f + eq.blue * 0.114f
                eLum in 0.22f..0.85f
            } ?: Color(0xFFFFB200)
            else -> it
        }
    }

    var repoInput by remember(uiState.githubRepo) { mutableStateOf(uiState.githubRepo) }

    Box(Modifier.fillMaxSize().background(bg).safeDrawingPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.settings), fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = textPrimary)
                    Text("Digit. · v${uiState.appVersion} · Open-Source Clean 3D", fontFamily = DigitFonts.Mono, fontSize = 11.sp, color = textSecondary)
                }
                Box(Modifier.size(40.dp).clip(CircleShape).background(cardBg).border(1.dp, border, CircleShape).clickable { onClose() }, contentAlignment = Alignment.Center) {
                    Icon(CalcIcons.Close, contentDescription = "Close settings", tint = textPrimary, modifier = Modifier.size(20.dp))
                }
            }

            SectionHeader(stringResource(R.string.materials), "${uiState.materials.size} Previews", textPrimary, accent)
            LazyRow(contentPadding = PaddingValues(end = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(uiState.materials, key = { it.id }) { m ->
                    ThemePreviewCard(m, m.id == mat.id, m.requiresUnlock && !uiState.hasUnlockedToybox, accent) { onSelectMaterial(m.id) }
                }
            }

            // Spotlight card
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.width(60.dp).height(92.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))) {
                    BackdropPreview(mat, Modifier.fillMaxSize())
                    Column(Modifier.fillMaxSize().padding(vertical = 8.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                        Text("5+12%", fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = mat.primaryText.copy(alpha = 0.85f))
                        Text("12%", fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = mat.previewAccent)
                        MiniDots(mat, 3.5f)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(mat.name.uppercase(), fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp, color = accent)
                    Spacer(Modifier.height(4.dp))
                    Text(mat.description, fontFamily = DigitFonts.Body, fontSize = 12.5.sp, lineHeight = 17.sp, color = textPrimary.copy(alpha = 0.85f))
                }
            }

            SectionHeader(stringResource(R.string.app_icon), "2 Icons", textPrimary, accent)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconCard("Sunny Wink", "Default · Adaptive + Themed", R.drawable.icon_preview_digit, uiState.selectedAppIcon == "digit", accent, cardBg, border, textPrimary, textSecondary, Modifier.weight(1f)) { onSelectIcon("digit") }
                IconCard("Sunny Dark", "Dark · Adaptive + Themed", R.drawable.icon_preview_digit_dark, uiState.selectedAppIcon == "digit_dark", accent, cardBg, border, textPrimary, textSecondary, Modifier.weight(1f)) { onSelectIcon("digit_dark") }
            }

            SectionHeader("Display & 3D", null, textPrimary, accent)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                ToggleRow(stringResource(R.string.floating_keypad), "Borderless floating numeral grid", uiState.floatingKeypad, accent, textPrimary, textSecondary, onToggleFloating)
                ToggleRow(stringResource(R.string.tilt_parallax), "Subtle gravity tilt on 3D geometry", uiState.motionParallaxEnabled, accent, textPrimary, textSecondary, onToggleParallax)
                ToggleRow(stringResource(R.string.live_preview), "Show real-time = preview under expression", uiState.livePreviewEnabled, accent, textPrimary, textSecondary, onToggleLivePreview)
                ToggleRow(stringResource(R.string.scientific_drawer), "Expand trig, logs, factorial & edit tools", uiState.scientificExpanded, accent, textPrimary, textSecondary, onToggleScientific)
            }

            SectionHeader("Audio & Haptics", null, textPrimary, accent)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleRow(stringResource(R.string.sound_effects), "19 CC0 SoundKit UI Playful sounds + bouncy haptics", uiState.soundEnabled, accent, textPrimary, textSecondary, onToggleSound)
                if (uiState.soundEnabled) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(CalcIcons.VolumeUp, contentDescription = null, tint = textSecondary, modifier = Modifier.size(18.dp))
                        Slider(value = uiState.soundVolume, onValueChange = onVolumeChange, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.16f)))
                        Text("${(uiState.soundVolume * 100).toInt()}%", fontFamily = DigitFonts.Mono, fontSize = 11.sp, color = textSecondary, modifier = Modifier.width(34.dp))
                    }
                }
                Text(stringResource(R.string.haptics_title), fontFamily = DigitFonts.Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = textPrimary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HapticStrength.entries.forEach { st ->
                        val active = st == uiState.hapticStrength
                        Box(
                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                .clickable { onSelectHapticStrength(st, view) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(st.label, fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = if (active) Color.Black else textPrimary)
                        }
                    }
                }
            }

            SectionHeader(stringResource(R.string.software_update), "GitHub Releases", textPrimary, accent)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, border, RoundedCornerShape(16.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = repoInput, onValueChange = { repoInput = it },
                    label = { Text(stringResource(R.string.github_repo_label), fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = DigitFonts.Mono, fontSize = 13.sp, color = textPrimary),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = Color.White.copy(alpha = 0.22f), focusedLabelColor = accent, unfocusedLabelColor = textSecondary, cursorColor = accent),
                    modifier = Modifier.fillMaxWidth()
                )
                ToggleRow(stringResource(R.string.auto_check_updates), "Rate-limited HTTPS check on launch", uiState.autoCheckUpdates, accent, textPrimary, textSecondary, onToggleAutoUpdate)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionBtn(CalcIcons.Check, "Save Repo", Color.White.copy(alpha = 0.08f), border, textPrimary, Modifier.weight(1f)) { onSaveRepo(repoInput) }
                    ActionBtn(CalcIcons.Sparkle, if (uiState.isCheckingUpdate) "Checking…" else stringResource(R.string.check_for_updates), accent, Color.Transparent, Color.Black, Modifier.weight(1.25f)) { onSaveRepo(repoInput); onCheckUpdates() }
                }
                if (uiState.isCheckingUpdate) LinearProgressIndicator(Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)), color = accent, trackColor = Color.White.copy(alpha = 0.14f))
                uiState.updateStatusMessage?.takeIf { it.isNotBlank() }?.let { Text(it, fontFamily = DigitFonts.Mono, fontSize = 11.sp, color = textSecondary) }
            }

            ActionBtn(CalcIcons.Copy, stringResource(R.string.copy_diagnostics), cardBg, border, textPrimary, Modifier.fillMaxWidth(), onCopyDiagnostics)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun IconCard(label: String, subtitle: String, resId: Int, selected: Boolean, accent: Color, cardBg: Color, border: Color, primary: Color, secondary: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(cardBg).border(if (selected) 2.dp else 1.dp, if (selected) accent else border, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(48.dp)) {
            Image(painterResource(resId), contentDescription = label, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
            if (selected) Box(Modifier.align(Alignment.TopEnd).size(17.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                Icon(CalcIcons.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(11.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(label, fontFamily = DigitFonts.Body, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontFamily = DigitFonts.Body, fontSize = 10.5.sp, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ThemePreviewCard(mat: DigitMaterial, selected: Boolean, locked: Boolean, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(Modifier.width(96.dp).height(142.dp).clip(shape).border(if (selected) 2.5.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.2f), shape)) {
            BackdropPreview(mat, Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("5+12%", fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = mat.primaryText.copy(alpha = 0.78f))
                    if (locked) Text("500", fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 8.sp, color = Color.White, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 4.dp, vertical = 1.dp))
                    else if (mat.isNew) Text("NEW", fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 7.sp, color = Color.Black, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFFC6F135)).padding(horizontal = 4.dp, vertical = 1.dp))
                }
                Box(contentAlignment = Alignment.Center) {
                    Text("12%", fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = Color.Black.copy(alpha = if (mat.isLightBackdrop) 0.16f else 0.35f), modifier = Modifier.padding(start = 2.dp, top = 2.dp))
                    Text("12%", fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 25.sp, color = mat.previewAccent)
                }
                MiniDots(mat, 5f)
            }
            if (locked) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
        }
        Spacer(Modifier.height(5.dp))
        Text(mat.name, fontFamily = DigitFonts.Display, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (selected) accent else Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (selected) Box(Modifier.padding(top = 2.dp).size(4.dp).clip(CircleShape).background(accent))
    }
}

@Composable
private fun BackdropPreview(mat: DigitMaterial, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        when (mat.shaderMode) {
            17 -> { drawRect(Brush.verticalGradient(listOf(Color(0xFF06091A), Color(0xFF101534), Color(0xFF050712)))); drawCircle(Color(0x662EF2B8), w * 0.85f, Offset(w * 0.3f, h * 0.35f)); drawCircle(Color(0x669A56FF), w * 0.8f, Offset(w * 0.8f, h * 0.58f)) }
            11 -> { drawRect(Brush.verticalGradient(listOf(Color(0xFF050712), Color(0xFF0E1830), Color(0xFF04060E)))); for (i in 1..5) drawLine(Color(0x2800F5D4), Offset(w * i / 5f, 0f), Offset(w * i / 5f, h)); for (j in 1..7) drawLine(Color(0x2200F5D4), Offset(0f, h * j / 7f), Offset(w, h * j / 7f)); drawCircle(Color(0x40FF2A85), w * 0.55f, Offset(w * 0.82f, h * 0.25f)) }
            16 -> { drawRect(Color(0xFF092458)); for (i in 1..5) drawLine(Color(0x389AD8FF), Offset(w * i / 5f, 0f), Offset(w * i / 5f, h)); for (j in 1..7) drawLine(Color(0x389AD8FF), Offset(0f, h * j / 7f), Offset(w, h * j / 7f)) }
            18 -> { drawRect(Color.Black); drawCircle(Color(0x40C6F135), w * 0.65f, Offset(w * 0.5f, h * 0.44f)) }
            14 -> drawRect(Brush.radialGradient(listOf(Color(0xFF4A190B), Color(0xFF120705)), Offset(w * 0.5f, h * 0.45f), h * 0.65f))
            15 -> drawRect(Brush.radialGradient(listOf(Color(0xFF1B4A3A), Color(0xFF071511)), Offset(w * 0.5f, h * 0.45f), h * 0.65f))
            12 -> drawRect(Brush.linearGradient(listOf(Color(0xFF0E1117), Color(0xFF39465A), Color(0xFF0A0D12))))
            13 -> { drawRect(Brush.linearGradient(listOf(Color(0xFFEDF3FF), Color(0xFFDCE6FA), Color(0xFFF6F9FF)))); drawCircle(Color(0x337C3AED), w * 0.55f, Offset(w * 0.25f, h * 0.35f)) }
            2 -> { drawRect(Color(0xFF05040A)); drawCircle(Color(0x44FF8BF5), w * 0.62f, Offset(w * 0.32f, h * 0.38f)); drawCircle(Color(0x4442E8FF), w * 0.55f, Offset(w * 0.72f, h * 0.52f)) }
            3 -> { drawRect(Color.White); drawCircle(Color(0x281246E0), w * 0.6f, Offset(w * 0.35f, h * 0.42f)); drawCircle(Color(0x28FF389C), w * 0.5f, Offset(w * 0.75f, h * 0.48f)) }
            4 -> { drawRect(Color(0xFFF2F2F0)); for (k in -4..8) drawLine(Color(0x241E1E1E), Offset(k * 16f, 0f), Offset(k * 16f + 60f, h)) }
            5 -> { drawRect(Color(0xFFEDE6DD)); drawCircle(Color(0x44FF5E7B), w * 0.55f, Offset(w * 0.25f, h * 0.3f)); drawCircle(Color(0x442EC4B6), w * 0.55f, Offset(w * 0.8f, h * 0.65f)) }
            7 -> drawRect(Brush.verticalGradient(listOf(Color(0xFFD5E6B8), Color(0xFF6B8F56), Color(0xFF28422B))))
            9 -> drawRect(Brush.linearGradient(listOf(Color(0xFF7B6EF6), Color(0xFF5CE1E6), Color(0xFFF88DFF))))
            8 -> drawRect(Brush.verticalGradient(listOf(Color(0xFFE9E9E9), Color(0xFFB5B5B5), Color(0xFF7E7E7E))))
            10 -> { drawRect(Color(0xFF040406)); val p = Path().apply { moveTo(w * 0.15f, h * 0.25f); lineTo(w * 0.85f, h * 0.35f); lineTo(w * 0.65f, h * 0.75f); close() }; drawPath(p, Color(0x45FFFFFF), style = Stroke(1.2f)) }
            else -> { drawRect(mat.backgroundColor); drawCircle(Color.White.copy(alpha = if (mat.isLightBackdrop) 0.18f else 0.08f), w * 0.65f, Offset(w * 0.5f, h * 0.44f)) }
        }
    }
}

@Composable
private fun MiniDots(mat: DigitMaterial, d: Float) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (r in 0..2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (c in 0..3) Box(Modifier.size(d.dp).clip(CircleShape).background(when { r == 2 && c == 3 -> mat.equalsColor; c == 3 -> mat.operatorColor; else -> mat.primaryText.copy(alpha = 0.72f) }))
        }
    }
}

@Composable
private fun SectionHeader(title: String, tag: String?, primary: Color, accent: Color) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 1.5.sp, color = primary.copy(alpha = 0.72f))
        if (tag != null) Text(tag, fontFamily = DigitFonts.Mono, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, color = accent)
    }

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, accent: Color, primary: Color, secondary: Color, onChange: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontFamily = DigitFonts.Body, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = primary)
            Text(subtitle, fontFamily = DigitFonts.Body, fontSize = 11.5.sp, color = secondary)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent, uncheckedThumbColor = Color.White.copy(alpha = 0.8f), uncheckedTrackColor = Color.White.copy(alpha = 0.16f)))
    }

@Composable
private fun ActionBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, bg: Color, border: Color, tint: Color, modifier: Modifier, onClick: () -> Unit) =
    Row(modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp, border, RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, fontFamily = DigitFonts.Body, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
