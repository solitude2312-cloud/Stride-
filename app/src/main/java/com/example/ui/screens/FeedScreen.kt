package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.ProgressionEngine
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.ui.StrideUiState
import com.example.ui.components.CharacterAvatar
import com.example.ui.theme.StrideTheme
import java.io.File

@Composable
fun FeedScreen(
    state: StrideUiState,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }

    val feedItems = remember(state.tasks, selectedCategory) {
        state.tasks
            .filter { it.status == TaskStatus.COMPLETED || it.status == TaskStatus.MISSED }
            .filter { selectedCategory == null || it.category == selectedCategory }
            .sortedByDescending { it.actualEndUtc ?: it.scheduledEndUtc }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Activity Feed", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Verified logs & companion reactions", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedFilterChip("All", selectedCategory == null, { selectedCategory = null })
                TaskCategory.entries.forEach { cat ->
                    FeedFilterChip(cat.label, selectedCategory == cat, { selectedCategory = cat })
                }
            }
        }

        if (feedItems.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No logged activities yet", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Complete a scheduled block with photo proof to post it here.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            }
        } else {
            items(feedItems, key = { it.id }) { task ->
                StravaFeedCard(task = task, characterAvatar = state.character.avatarStyleId, characterPalette = state.character.paletteId, characterName = state.character.name)
            }
        }
    }
}

@Composable
private fun FeedFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = StrideTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) colors.primaryAccent.copy(alpha = 0.22f) else colors.card)
            .border(1.dp, if (selected) colors.primaryAccent else colors.border, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.primaryAccent else colors.textSecondary)
    }
}

@Composable
private fun StravaFeedCard(
    task: StrideTask,
    characterAvatar: Int,
    characterPalette: Int,
    characterName: String
) {
    val colors = StrideTheme.colors
    val catColor = when (task.category) {
        TaskCategory.ACADEMICS -> colors.academics
        TaskCategory.SPORTS -> colors.sports
        TaskCategory.HEALTH -> colors.health
    }
    val catIcon = when (task.category) {
        TaskCategory.ACADEMICS -> Icons.Filled.MenuBook
        TaskCategory.SPORTS -> Icons.Filled.DirectionsRun
        TaskCategory.HEALTH -> Icons.Filled.Favorite
    }
    val isCompleted = task.status == TaskStatus.COMPLETED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(16.dp)
            .testTag("feed_card_${task.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(catColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(catIcon, contentDescription = task.category.label, tint = catColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(task.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        text = "${task.category.label} · ${TimeUtils.formatDateTimeShort(task.actualEndUtc ?: task.scheduledEndUtc)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            Text(
                text = if (isCompleted) "VERIFIED" else "MISSED",
                style = MaterialTheme.typography.labelSmall,
                color = if (isCompleted) colors.hpGreen else colors.hpRed,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        // Planned vs Actual + XP / HP / SP deltas
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeedMetric("Planned", "${task.plannedMinutes}m", Modifier.weight(1f))
            FeedMetric("Actual", if (isCompleted) "${task.actualDurationMinutes}m" else "0m", Modifier.weight(1f))
            FeedMetric(
                label = "XP",
                value = if (task.xpDelta.signum() >= 0) "+${ProgressionEngine.formatCompact(task.xpDelta)}" else ProgressionEngine.formatCompact(task.xpDelta),
                modifier = Modifier.weight(1f),
                valueColor = if (task.xpDelta.signum() >= 0) colors.hpGreen else colors.hpRed
            )
            FeedMetric(
                label = "HP/SP",
                value = "${if (task.hpDelta >= 0) "+${task.hpDelta}" else task.hpDelta} / ${if (task.spDelta >= 0) "+${task.spDelta}" else task.spDelta}",
                modifier = Modifier.weight(1.2f),
                valueColor = if (isCompleted) colors.shieldStart else colors.hpAmber
            )
        }

        if (!task.proofImagePath.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            AsyncImage(
                model = File(task.proofImagePath),
                contentDescription = "Proof image for ${task.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        if (task.characterComment.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background)
                    .padding(10.dp)
            ) {
                CharacterAvatar(characterAvatar, characterPalette, size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(characterName, style = MaterialTheme.typography.labelSmall, color = colors.secondaryAccent)
                    Spacer(Modifier.height(2.dp))
                    Text(task.characterComment, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun FeedMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = StrideTheme.colors.textPrimary
) {
    val colors = StrideTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = valueColor)
    }
}
