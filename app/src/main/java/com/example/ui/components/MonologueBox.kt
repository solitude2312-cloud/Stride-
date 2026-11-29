package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CharacterMood
import com.example.domain.CharacterPack
import com.example.ui.theme.StrideTheme
import kotlinx.coroutines.delay

@Composable
fun MonologueBox(
    character: CharacterPack,
    mood: CharacterMood,
    monologueText: String,
    onTapCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    var visibleChars by remember(monologueText) { mutableIntStateOf(0) }

    LaunchedEffect(monologueText) {
        visibleChars = 0
        val len = monologueText.length
        while (visibleChars < len) {
            delay(14L)
            visibleChars = (visibleChars + 2).coerceAtMost(len)
        }
    }

    val moodColor = when (mood) {
        CharacterMood.THRIVING -> colors.hpGreen
        CharacterMood.STEADY -> colors.secondaryAccent
        CharacterMood.STRAINED -> colors.hpAmber
        CharacterMood.DOWN -> colors.hpRed
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable {
                if (visibleChars < monologueText.length) {
                    visibleChars = monologueText.length
                } else {
                    onTapCycle()
                }
            }
            .animateContentSize()
            .padding(16.dp)
            .testTag("monologue_box")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CharacterAvatar(
                    avatarStyleId = character.avatarStyleId,
                    paletteId = character.paletteId,
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = character.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(moodColor.copy(alpha = 0.16f))
                    .border(1.dp, moodColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = mood.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = moodColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = monologueText.take(visibleChars),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary
        )
    }
}
