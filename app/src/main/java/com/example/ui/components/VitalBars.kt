package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ProgressionEngine
import com.example.domain.ShieldAbsorbEvent
import com.example.ui.theme.StrideTheme
import java.math.BigInteger

@Composable
fun VitalBarsPanel(
    hp: Int,
    shieldPoints: Int,
    yearlyUnlocked: Boolean,
    isDownState: Boolean,
    absorbEvent: ShieldAbsorbEvent?,
    onDismissAbsorb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val hpFraction by animateFloatAsState(
        targetValue = (hp.toFloat() / ProgressionEngine.MAX_HP.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hp_anim"
    )
    val hpColor = when {
        hp > 100 -> colors.hpGreen
        hp >= 50 -> colors.hpAmber
        else -> colors.hpRed
    }

    val spFraction = (shieldPoints.toFloat() / ProgressionEngine.MAX_SP.toFloat()).coerceIn(0f, 1f)
    val glowAlpha = (0.15f + spFraction * 0.70f).coerceIn(0.15f, 0.85f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(
                width = if (yearlyUnlocked) 1.5.dp else 1.dp,
                color = if (yearlyUnlocked) colors.primaryAccent.copy(alpha = 0.7f) else colors.border,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        // HP Bar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HP",
                    style = MaterialTheme.typography.labelLarge,
                    color = hpColor,
                    fontWeight = FontWeight.Bold
                )
                if (isDownState) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "DOWN STATE · 0.5x XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.hpRed,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.hpRed.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "HP $hp/${ProgressionEngine.MAX_HP}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                modifier = Modifier.testTag("hp_value_text")
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(hpFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(hpColor)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Shield Points Segmented Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (yearlyUnlocked) "AEGIS SHIELD" else "SHIELD",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.shieldStart,
                    fontWeight = FontWeight.Bold
                )
                AnimatedVisibility(
                    visible = absorbEvent != null,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut()
                ) {
                    absorbEvent?.let { ev ->
                        Text(
                            text = "Absorbed ${ev.absorbed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.shieldStart,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.shieldStart.copy(alpha = 0.2f))
                                .clickable { onDismissAbsorb() }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = "SP $shieldPoints/${ProgressionEngine.MAX_SP}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                modifier = Modifier.testTag("sp_value_text")
            )
        }
        Spacer(Modifier.height(6.dp))

        // 10-segment Shield bar with intensifying glow
        val segments = 10
        val pointsPerSegment = ProgressionEngine.MAX_SP / segments
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .then(
                    if (shieldPoints > 0) {
                        Modifier.shadow(
                            elevation = (4 + (spFraction * 12)).dp,
                            shape = RoundedCornerShape(999.dp),
                            ambientColor = colors.shieldStart.copy(alpha = glowAlpha),
                            spotColor = colors.shieldEnd.copy(alpha = glowAlpha)
                        )
                    } else Modifier
                ),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (idx in 0 until segments) {
                val segStart = idx * pointsPerSegment
                val fill = ((shieldPoints - segStart).toFloat() / pointsPerSegment.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.background)
                        .then(
                            if (yearlyUnlocked) {
                                Modifier.border(0.75.dp, colors.shieldStart.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            } else Modifier
                        )
                ) {
                    if (fill > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(colors.shieldStart, colors.shieldEnd)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BigIntXpText(
    xp: BigInteger,
    prefix: String = "",
    color: Color = StrideTheme.colors.textPrimary,
    modifier: Modifier = Modifier
) {
    var showFull by remember { mutableStateOf(false) }
    val display = if (showFull) ProgressionEngine.formatFull(xp) else ProgressionEngine.formatCompact(xp)
    Text(
        text = "$prefix$display",
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { showFull = !showFull }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    )
}
