package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AvatarPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val primary: Color,
    val accent: Color
)

private val AvatarPalettes = listOf(
    AvatarPalette(Color(0xFF171E2B), Color(0xFF0D1118), Color(0xFFFC4C02), Color(0xFF00D4FF)),
    AvatarPalette(Color(0xFF12232B), Color(0xFF0B1419), Color(0xFF00D4FF), Color(0xFF38BDF8)),
    AvatarPalette(Color(0xFF1A1E2E), Color(0xFF0F121D), Color(0xFF818CF8), Color(0xFF34D399)),
    AvatarPalette(Color(0xFF241B12), Color(0xFF140F0A), Color(0xFFFACC15), Color(0xFFFC4C02)),
    AvatarPalette(Color(0xFF13251D), Color(0xFF0B1511), Color(0xFF22C55E), Color(0xFF00D4FF)),
    AvatarPalette(Color(0xFF28151C), Color(0xFF160B0F), Color(0xFFF43F5E), Color(0xFFF59E0B)),
    AvatarPalette(Color(0xFF1E222A), Color(0xFF111318), Color(0xFFE2E8F0), Color(0xFF60A5FA)),
    AvatarPalette(Color(0xFF211B2E), Color(0xFF130F1B), Color(0xFFC084FC), Color(0xFF00D4FF))
)

@Composable
fun CharacterAvatar(
    avatarStyleId: Int,
    paletteId: Int,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val palette = AvatarPalettes[paletteId.coerceIn(0, AvatarPalettes.lastIndex)]
    val style = avatarStyleId.coerceIn(0, 7)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(palette.bgTop, palette.bgBottom)))
            .border(1.5.dp, palette.primary.copy(alpha = 0.7f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val strokeW = w * 0.07f

            when (style) {
                0 -> {
                    // Forward Stride Visor & Chevron
                    val path = Path().apply {
                        moveTo(w * 0.25f, h * 0.72f)
                        lineTo(cx, h * 0.26f)
                        lineTo(w * 0.75f, h * 0.72f)
                    }
                    drawPath(path, palette.primary, style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawCircle(palette.accent, radius = w * 0.11f, center = Offset(cx, h * 0.58f))
                }
                1 -> {
                    // Coach Stopwatch Crest
                    drawCircle(palette.primary, radius = w * 0.28f, style = Stroke(strokeW))
                    drawLine(palette.accent, Offset(cx, cy), Offset(cx + w * 0.16f, cy - h * 0.14f), strokeW, StrokeCap.Round)
                    drawLine(palette.primary, Offset(cx - w * 0.1f, h * 0.16f), Offset(cx + w * 0.1f, h * 0.16f), strokeW, StrokeCap.Round)
                }
                2 -> {
                    // Twin Peak Summit
                    val p1 = Path().apply {
                        moveTo(w * 0.18f, h * 0.72f)
                        lineTo(w * 0.42f, h * 0.34f)
                        lineTo(w * 0.62f, h * 0.62f)
                        lineTo(w * 0.82f, h * 0.42f)
                    }
                    drawPath(p1, palette.primary, style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawCircle(palette.accent, radius = w * 0.08f, center = Offset(w * 0.72f, h * 0.26f))
                }
                3 -> {
                    // Scholar Astrolabe Rings
                    drawOval(palette.primary, topLeft = Offset(w * 0.18f, h * 0.32f), size = Size(w * 0.64f, h * 0.36f), style = Stroke(strokeW * 0.8f))
                    drawCircle(palette.accent, radius = w * 0.14f, center = Offset(cx, cy))
                    drawCircle(palette.primary, radius = w * 0.32f, style = Stroke(strokeW * 0.6f))
                }
                4 -> {
                    // Aegis Shield Emblem
                    val shield = Path().apply {
                        moveTo(cx, h * 0.20f)
                        lineTo(w * 0.76f, h * 0.32f)
                        lineTo(w * 0.70f, h * 0.66f)
                        lineTo(cx, h * 0.82f)
                        lineTo(w * 0.30f, h * 0.66f)
                        lineTo(w * 0.24f, h * 0.32f)
                        close()
                    }
                    drawPath(shield, palette.primary, style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawLine(palette.accent, Offset(cx, h * 0.34f), Offset(cx, h * 0.66f), strokeW * 0.9f, StrokeCap.Round)
                }
                5 -> {
                    // Cyber Navigator Hex Core
                    drawArc(palette.accent, startAngle = -45f, sweepAngle = 270f, useCenter = false, topLeft = Offset(w * 0.22f, h * 0.22f), size = Size(w * 0.56f, h * 0.56f), style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawRect(palette.primary, topLeft = Offset(cx - w * 0.1f, cy - h * 0.1f), size = Size(w * 0.2f, h * 0.2f))
                }
                6 -> {
                    // Pulse Waveform
                    val wave = Path().apply {
                        moveTo(w * 0.16f, cy)
                        lineTo(w * 0.34f, cy)
                        lineTo(w * 0.44f, h * 0.26f)
                        lineTo(w * 0.56f, h * 0.74f)
                        lineTo(w * 0.66f, cy)
                        lineTo(w * 0.84f, cy)
                    }
                    drawPath(wave, palette.accent, style = Stroke(strokeW, cap = StrokeCap.Round))
                }
                else -> {
                    // Solar Compass Star
                    drawLine(palette.primary, Offset(cx, h * 0.18f), Offset(cx, h * 0.82f), strokeW, StrokeCap.Round)
                    drawLine(palette.primary, Offset(w * 0.18f, cy), Offset(w * 0.82f, cy), strokeW, StrokeCap.Round)
                    drawCircle(palette.accent, radius = w * 0.14f, center = Offset(cx, cy))
                }
            }
        }
    }
}
