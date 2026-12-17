package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.local.AppPrefs
import com.example.i18n.LocalStrings
import com.example.ui.theme.DegenPalette
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.deriveGridHexFromBg
import com.example.ui.theme.deriveSurfaceHexFromBg
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PaletteColorRole {
    BG,
    BULL,
    BEAR,
    GRID,
    TEXT,
    ACCENT
}

private fun hexToHsl(hex: Long): FloatArray {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL((hex and 0xFFFFFFFFL).toInt(), hsl)
    return hsl
}

private fun hslToHex(h: Float, s: Float, l: Float): Long {
    val argb = ColorUtils.HSLToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l.coerceIn(0.02f, 0.98f)))
    return argb.toLong() and 0xFFFFFFFFL
}

private fun formatHexRgb(hex: Long): String = String.format("#%06X", (hex and 0xFFFFFFL))

private fun parseHexRgb(input: String): Long? {
    val clean = input.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    return if (clean.length == 6) (0xFF000000L or parsed) else parsed
}

@Composable
fun CustomPaletteEditor(
    prefs: AppPrefs,
    onApplyCustomPalette: (
        accentHex: Long,
        bgHex: Long,
        gridHex: Long,
        bullHex: Long,
        bearHex: Long,
        textHex: Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    var draftBg by remember(prefs.chartBgColorHex) { mutableLongStateOf(prefs.chartBgColorHex) }
    var draftBull by remember(prefs.bullCandleColorHex) { mutableLongStateOf(prefs.bullCandleColorHex) }
    var draftBear by remember(prefs.bearCandleColorHex) { mutableLongStateOf(prefs.bearCandleColorHex) }
    var draftGrid by remember(prefs.gridColorHex) { mutableLongStateOf(prefs.gridColorHex) }
    var draftText by remember(prefs.textColorHex) { mutableLongStateOf(prefs.textColorHex) }
    var draftAccent by remember(prefs.accentColorHex) { mutableLongStateOf(prefs.accentColorHex) }
    var selectedRole by remember { mutableStateOf(PaletteColorRole.BG) }

    val previewPalette = remember(draftBg, draftBull, draftBear, draftGrid, draftText, draftAccent) {
        DegenPalette.fromConfig(
            isDarkMode = Color(draftBg).luminance() <= 0.50f,
            accentHex = draftAccent,
            bgHex = draftBg,
            surfaceHex = deriveSurfaceHexFromBg(draftBg),
            gridHex = draftGrid,
            bullHex = draftBull,
            bearHex = draftBear,
            textPrimaryHex = draftText
        )
    }

    fun currentRoleHex(): Long = when (selectedRole) {
        PaletteColorRole.BG -> draftBg
        PaletteColorRole.BULL -> draftBull
        PaletteColorRole.BEAR -> draftBear
        PaletteColorRole.GRID -> draftGrid
        PaletteColorRole.TEXT -> if (draftText != 0L) draftText else (previewPalette.textPrimary.toArgb().toLong() and 0xFFFFFFFFL)
        PaletteColorRole.ACCENT -> draftAccent
    }

    val initialHsl = remember(selectedRole, draftBg, draftBull, draftBear, draftGrid, draftText, draftAccent) {
        hexToHsl(currentRoleHex())
    }
    var hue by remember(
        selectedRole,
        prefs.chartBgColorHex,
        prefs.bullCandleColorHex,
        prefs.bearCandleColorHex,
        prefs.gridColorHex,
        prefs.textColorHex,
        prefs.accentColorHex
    ) { mutableFloatStateOf(initialHsl[0]) }
    var sat by remember(
        selectedRole,
        prefs.chartBgColorHex,
        prefs.bullCandleColorHex,
        prefs.bearCandleColorHex,
        prefs.gridColorHex,
        prefs.textColorHex,
        prefs.accentColorHex
    ) { mutableFloatStateOf(initialHsl[1]) }
    var light by remember(
        selectedRole,
        prefs.chartBgColorHex,
        prefs.bullCandleColorHex,
        prefs.bearCandleColorHex,
        prefs.gridColorHex,
        prefs.textColorHex,
        prefs.accentColorHex
    ) { mutableFloatStateOf(initialHsl[2]) }
    var hexText by remember(selectedRole, draftBg, draftBull, draftBear, draftGrid, draftText, draftAccent) {
        mutableStateOf(formatHexRgb(currentRoleHex()))
    }

    fun updateRoleHex(newHex: Long) {
        when (selectedRole) {
            PaletteColorRole.BG -> {
                draftBg = newHex
                draftGrid = deriveGridHexFromBg(newHex)
            }
            PaletteColorRole.BULL -> draftBull = newHex
            PaletteColorRole.BEAR -> draftBear = newHex
            PaletteColorRole.GRID -> draftGrid = newHex
            PaletteColorRole.TEXT -> draftText = newHex
            PaletteColorRole.ACCENT -> draftAccent = newHex
        }
        hexText = formatHexRgb(newHex)
    }

    fun commitWheelHsl(newHue: Float, newSat: Float, newLight: Float) {
        hue = newHue
        sat = newSat
        light = newLight
        updateRoleHex(hslToHex(newHue, newSat, newLight))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("custom_palette_editor")
            .clip(RoundedCornerShape(14.dp))
            .background(palette.card)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.paletteEditorTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.paletteEditorSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Live synchronized mini preview (Chart + derived UI bar & card)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(previewPalette.bgVoid)
                .border(1.dp, previewPalette.border, RoundedCornerShape(12.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(previewPalette.surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "BTC/USDT · 15m",
                    style = MaterialTheme.typography.labelMedium,
                    color = previewPalette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(previewPalette.accentDim)
                        .border(1.dp, previewPalette.accent, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = strings.paletteSyncedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = previewPalette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                val w = size.width
                val h = size.height
                // Grid lines
                for (i in 1..3) {
                    val y = h * (i / 4f)
                    drawLine(previewPalette.gridLine, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                }
                for (i in 1..5) {
                    val x = w * (i / 6f)
                    drawLine(previewPalette.gridLine, Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)
                }
                // Mini candles
                val sampleBars = listOf(
                    Triple(0.58f, 0.44f, true),
                    Triple(0.46f, 0.54f, false),
                    Triple(0.52f, 0.34f, true),
                    Triple(0.36f, 0.24f, true),
                    Triple(0.28f, 0.40f, false),
                    Triple(0.38f, 0.18f, true)
                )
                val step = w / (sampleBars.size + 1)
                sampleBars.forEachIndexed { idx, (openF, closeF, isBull) ->
                    val cx = step * (idx + 1)
                    val col = if (isBull) previewPalette.bull else previewPalette.bear
                    val topY = minOf(openF, closeF) * h
                    val botY = maxOf(openF, closeF) * h
                    drawLine(col, Offset(cx, (topY - 7f).coerceAtLeast(4f)), Offset(cx, (botY + 7f).coerceAtMost(h - 4f)), strokeWidth = 2f)
                    drawRect(
                        color = col,
                        topLeft = Offset(cx - 7f, topY),
                        size = Size(14f, (botY - topY).coerceAtLeast(4f))
                    )
                }
            }
        }

        // Target Role Selector Chips
        val roleItems = listOf(
            Triple(PaletteColorRole.BG, strings.paletteRoleBg, draftBg),
            Triple(PaletteColorRole.BULL, strings.paletteRoleBull, draftBull),
            Triple(PaletteColorRole.BEAR, strings.paletteRoleBear, draftBear),
            Triple(PaletteColorRole.GRID, strings.paletteRoleGrid, draftGrid),
            Triple(PaletteColorRole.TEXT, strings.paletteRoleText, if (draftText != 0L) draftText else (previewPalette.textPrimary.toArgb().toLong() and 0xFFFFFFFFL)),
            Triple(PaletteColorRole.ACCENT, strings.paletteRoleAccent, draftAccent)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            roleItems.forEach { (role, label, hex) ->
                val sel = selectedRole == role
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .testTag("palette_role_${role.name}")
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) palette.accentDim else palette.bgVoid)
                        .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                        .clickable {
                            selectedRole = role
                            val hsl = hexToHsl(hex)
                            hue = hsl[0]
                            sat = hsl[1]
                            light = hsl[2]
                            hexText = formatHexRgb(hex)
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(1.dp, palette.border, CircleShape)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) palette.accent else palette.textPrimary,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Visual HSV Color Wheel + Hex & Sliders side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Color Wheel
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(126.dp)
                    .testTag("palette_color_wheel")
            ) {
                val hueColors = remember {
                    (0..360 step 30).map { Color.hsv(it.toFloat() % 360f, 1f, 1f) }
                }
                Canvas(
                    modifier = Modifier
                        .size(120.dp)
                        .pointerInput(selectedRole, light) {
                            detectTapGestures { pos ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val r = minOf(cx, cy).coerceAtLeast(1f)
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(r)
                                val angle = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                                commitWheelHsl(angle.toFloat(), (dist / r).coerceIn(0f, 1f), light)
                            }
                        }
                        .pointerInput(selectedRole, light) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val pos = change.position
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val r = minOf(cx, cy).coerceAtLeast(1f)
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(r)
                                val angle = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                                commitWheelHsl(angle.toFloat(), (dist / r).coerceIn(0f, 1f), light)
                            }
                        }
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.sweepGradient(hueColors, center = center),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = palette.border,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2f)
                    )
                    // Selection thumb
                    val rad = Math.toRadians(hue.toDouble())
                    val thumbDist = sat.coerceIn(0f, 1f) * radius
                    val tx = center.x + (cos(rad) * thumbDist).toFloat()
                    val ty = center.y + (sin(rad) * thumbDist).toFloat()
                    drawCircle(
                        color = Color(hslToHex(hue, sat, light)),
                        radius = 8.dp.toPx(),
                        center = Offset(tx, ty)
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.6f),
                        radius = 9.dp.toPx(),
                        center = Offset(tx, ty),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.8.dp.toPx(),
                        center = Offset(tx, ty),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }

            // Lightness + Saturation + Hex Input
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${strings.paletteLightnessLabel}: ${(light * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Slider(
                    value = light,
                    onValueChange = { commitWheelHsl(hue, sat, it) },
                    valueRange = 0.02f..0.98f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("palette_lightness_slider")
                )

                Text(
                    text = "${strings.paletteSaturationLabel}: ${(sat * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Slider(
                    value = sat,
                    onValueChange = { commitWheelHsl(hue, it, light) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("palette_saturation_slider")
                )

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        hexText = raw.uppercase().take(9)
                        parseHexRgb(raw)?.let { validHex ->
                            updateRoleHex(validHex)
                            val hsl = hexToHsl(validHex)
                            hue = hsl[0]
                            sat = hsl[1]
                            light = hsl[2]
                        }
                    },
                    label = { Text("HEX", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("palette_hex_input")
                )
            }
        }

        // Actions: Auto contrast text + Apply Palette
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedRole == PaletteColorRole.TEXT || draftText != 0L) {
                OutlinedButton(
                    onClick = {
                        draftText = 0L
                        onApplyCustomPalette(draftAccent, draftBg, draftGrid, draftBull, draftBear, 0L)
                        val autoHex = previewPalette.textPrimary.toArgb().toLong() and 0xFFFFFFFFL
                        if (selectedRole == PaletteColorRole.TEXT) {
                            val hsl = hexToHsl(autoHex)
                            hue = hsl[0]
                            sat = hsl[1]
                            light = hsl[2]
                            hexText = formatHexRgb(autoHex)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("palette_auto_text_btn")
                ) {
                    Text(
                        text = strings.paletteAutoTextBtn,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Button(
                onClick = {
                    onApplyCustomPalette(draftAccent, draftBg, draftGrid, draftBull, draftBear, draftText)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("palette_apply_btn")
            ) {
                Text(
                    text = strings.paletteApplyBtn,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ManualColorWheelToggle(
    isExpanded: Boolean,
    isCustomSelected: Boolean,
    selectedHex: Long,
    testTagPrefix: String,
    size: Dp = 28.dp,
    onClick: () -> Unit
) {
    val palette = LocalDegenColors.current
    val strings = LocalStrings.current
    val hueSpectrum = remember {
        (0..360 step 45).map { Color.hsv(it.toFloat() % 360f, 0.9f, 1f) }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .testTag("${testTagPrefix}_manual_toggle")
            .heightIn(min = size)
            .clip(RoundedCornerShape(999.dp))
            .background(if (isExpanded || isCustomSelected) palette.accentDim else palette.bgVoid)
            .border(
                width = if (isExpanded || isCustomSelected) 1.5.dp else 1.dp,
                color = if (isExpanded || isCustomSelected) palette.accent else palette.border,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size((size - 8.dp).coerceAtLeast(16.dp))
                .clip(CircleShape)
                .background(Brush.sweepGradient(hueSpectrum))
                .border(1.dp, palette.border, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(selectedHex))
                    .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
            )
        }
        Text(
            text = strings.manualColorPickBtn,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (isExpanded || isCustomSelected) palette.accent else palette.textSecondary,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun InlineColorPickerPanel(
    selectedHex: Long,
    testTagPrefix: String,
    onColorSelected: (Long) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val strings = LocalStrings.current

    val initialHsl = remember(selectedHex) { hexToHsl(selectedHex) }
    var hue by remember(selectedHex) { mutableFloatStateOf(initialHsl[0]) }
    var sat by remember(selectedHex) { mutableFloatStateOf(initialHsl[1]) }
    var light by remember(selectedHex) { mutableFloatStateOf(initialHsl[2]) }
    var hexText by remember(selectedHex) { mutableStateOf(formatHexRgb(selectedHex)) }

    fun applyHsl(newH: Float, newS: Float, newL: Float) {
        hue = newH
        sat = newS
        light = newL
        val nextHex = hslToHex(newH, newS, newL)
        hexText = formatHexRgb(nextHex)
        onColorSelected(nextHex)
    }

    val grayscaleQuickDots = remember {
        listOf(0xFF0A0A0CL, 0xFF3F3F46L, 0xFF7D818EL, 0xFFD4D4D8L, 0xFFF4F4F6L)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_manual_panel")
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(selectedHex))
                        .border(1.dp, palette.textPrimary, CircleShape)
                )
                Text(
                    text = strings.manualColorPickTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("${testTagPrefix}_manual_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.cancelLabel,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Neutral / Monochrome quick strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            grayscaleQuickDots.forEachIndexed { idx, monoHex ->
                val sel = selectedHex == monoHex
                val col = Color(monoHex)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .testTag("${testTagPrefix}_mono_$idx")
                        .clip(CircleShape)
                        .background(col)
                        .border(if (sel) 2.dp else 1.dp, if (sel) palette.accent else palette.border, CircleShape)
                        .clickable { onColorSelected(monoHex) }
                ) {
                    if (sel) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = hexText,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val hueColors = remember {
                (0..360 step 30).map { Color.hsv(it.toFloat() % 360f, 1f, 1f) }
            }
            Canvas(
                modifier = Modifier
                    .size(96.dp)
                    .testTag("${testTagPrefix}_manual_wheel")
                    .pointerInput(selectedHex) {
                        detectTapGestures { pos ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = minOf(cx, cy).coerceAtLeast(1f)
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            val dist = hypot(dx, dy).coerceAtMost(r)
                            val angle = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                            applyHsl(angle.toFloat(), (dist / r).coerceIn(0f, 1f), light)
                        }
                    }
                    .pointerInput(selectedHex) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val pos = change.position
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = minOf(cx, cy).coerceAtLeast(1f)
                            val dx = pos.x - cx
                            val dy = pos.y - cy
                            val dist = hypot(dx, dy).coerceAtMost(r)
                            val angle = ((atan2(dy, dx) * 180.0 / PI) + 360.0) % 360.0
                            applyHsl(angle.toFloat(), (dist / r).coerceIn(0f, 1f), light)
                        }
                    }
            ) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.sweepGradient(hueColors, center = center),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = palette.border,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2f)
                )
                val rad = Math.toRadians(hue.toDouble())
                val thumbDist = sat.coerceIn(0f, 1f) * radius
                val tx = center.x + (cos(rad) * thumbDist).toFloat()
                val ty = center.y + (sin(rad) * thumbDist).toFloat()
                drawCircle(color = Color(hslToHex(hue, sat, light)), radius = 7.dp.toPx(), center = Offset(tx, ty))
                drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(tx, ty), style = Stroke(width = 1.6.dp.toPx()))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "${strings.paletteLightnessLabel}: ${(light * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Slider(
                    value = light,
                    onValueChange = { applyHsl(hue, sat, it) },
                    valueRange = 0.02f..0.98f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag("${testTagPrefix}_manual_lightness")
                )
                Text(
                    text = "${strings.paletteSaturationLabel}: ${(sat * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Slider(
                    value = sat,
                    onValueChange = { applyHsl(hue, it, light) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag("${testTagPrefix}_manual_saturation")
                )
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        hexText = raw.uppercase().take(9)
                        parseHexRgb(raw)?.let { validHex ->
                            val hsl = hexToHsl(validHex)
                            hue = hsl[0]
                            sat = hsl[1]
                            light = hsl[2]
                            onColorSelected(validHex)
                        }
                    },
                    label = { Text("HEX", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_manual_hex_input")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchesWithManualPicker(
    swatches: List<Long>,
    selectedHex: Long,
    testTagPrefix: String,
    swatchTagPrefix: String? = null,
    swatchSize: Dp = 28.dp,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    var manualExpanded by remember { mutableStateOf(false) }
    val isCustomSelected = remember(swatches, selectedHex) {
        swatches.none { it == selectedHex }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEachIndexed { idx, hex ->
                val sel = selectedHex == hex
                val col = Color(hex)
                val baseMod = Modifier.size(swatchSize)
                val taggedMod = if (swatchTagPrefix != null) {
                    baseMod.testTag("${swatchTagPrefix}_$idx")
                } else {
                    baseMod
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = taggedMod
                        .clip(CircleShape)
                        .background(col)
                        .border(
                            width = if (sel) 2.5.dp else 1.dp,
                            color = if (sel) palette.textPrimary else palette.border,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(hex) }
                ) {
                    if (sel) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (col.luminance() > 0.45f) Color(0xFF0D1117) else Color.White,
                            modifier = Modifier.size((swatchSize * 0.48f).coerceAtLeast(11.dp))
                        )
                    }
                }
            }

            ManualColorWheelToggle(
                isExpanded = manualExpanded,
                isCustomSelected = isCustomSelected,
                selectedHex = selectedHex,
                testTagPrefix = testTagPrefix,
                size = swatchSize,
                onClick = { manualExpanded = !manualExpanded }
            )
        }

        AnimatedVisibility(
            visible = manualExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            InlineColorPickerPanel(
                selectedHex = selectedHex,
                testTagPrefix = testTagPrefix,
                onColorSelected = onColorSelected,
                onClose = { manualExpanded = false }
            )
        }
    }
}
