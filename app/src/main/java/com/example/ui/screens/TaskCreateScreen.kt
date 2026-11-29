package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TimeUtils
import com.example.ui.theme.StrideTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCreateScreen(
    existingTask: StrideTask?,
    onSave: suspend (Long?, String, TaskCategory, Long, Long, String) -> Result<Long>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val now = remember { System.currentTimeMillis() }
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var notes by remember { mutableStateOf(existingTask?.notes ?: "") }
    var category by remember { mutableStateOf(existingTask?.category ?: TaskCategory.ACADEMICS) }
    var startUtc by remember { mutableLongStateOf(existingTask?.scheduledStartUtc ?: now) }
    var durationMin by remember { mutableIntStateOf(existingTask?.plannedMinutes ?: 45) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val endUtc = startUtc + durationMin * 60_000L

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (existingTask == null) "Schedule Activity" else "Edit Activity",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it; errorMsg = null },
            label = { Text("Activity Title") },
            placeholder = { Text("e.g., Linear Algebra Practice, 5K Run") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_title_input")
        )

        Spacer(Modifier.height(16.dp))

        Text("Category", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskCategory.entries.forEach { cat ->
                val selected = cat == category
                val catColor = when (cat) {
                    TaskCategory.ACADEMICS -> colors.academics
                    TaskCategory.SPORTS -> colors.sports
                    TaskCategory.HEALTH -> colors.health
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) catColor.copy(alpha = 0.22f) else colors.card)
                        .border(1.5.dp, if (selected) catColor else colors.border, RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            category = cat
                            errorMsg = null
                        }
                        .testTag("category_${cat.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(cat.label, style = MaterialTheme.typography.labelLarge, color = if (selected) catColor else colors.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Start Time Window Controls
        Text("Start Time", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.card)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "${TimeUtils.formatDateTimeShort(startUtc)}  →  ${TimeUtils.formatClockTime(endUtc)}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.secondaryAccent
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { startUtc = System.currentTimeMillis(); errorMsg = null }) {
                    Text("Now")
                }
                OutlinedButton(onClick = { startUtc += 15 * 60_000L; errorMsg = null }) {
                    Text("+15m")
                }
                OutlinedButton(onClick = { startUtc += 60 * 60_000L; errorMsg = null }) {
                    Text("+1h")
                }
                OutlinedButton(onClick = {
                    val cur = System.currentTimeMillis()
                    startUtc = (startUtc - 15 * 60_000L).coerceAtLeast(cur - 5 * 60_000L)
                    errorMsg = null
                }) {
                    Text("-15m")
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Text("Planned Duration (${TimeUtils.formatDurationMinutes(durationMin)})", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 25, 45, 60, 90, 120).forEach { mins ->
                val selected = durationMin == mins
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.primaryAccent.copy(alpha = 0.2f) else colors.card)
                        .border(1.dp, if (selected) colors.primaryAccent else colors.border, RoundedCornerShape(10.dp))
                        .clickable {
                            durationMin = mins
                            errorMsg = null
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text("${mins}m", style = MaterialTheme.typography.labelLarge, color = if (selected) colors.primaryAccent else colors.textPrimary)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes / Session Plan (Optional)") },
            minLines = 3,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_notes_input")
        )

        if (errorMsg != null) {
            Spacer(Modifier.height(12.dp))
            Text(errorMsg!!, style = MaterialTheme.typography.bodyMedium, color = colors.hpRed)
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                scope.launch {
                    val res = onSave(existingTask?.id, title, category, startUtc, endUtc, notes)
                    res.onSuccess {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBack()
                    }.onFailure { err ->
                        errorMsg = err.localizedMessage ?: "Could not save task."
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_task_button")
        ) {
            Text(if (existingTask == null) "Schedule Block" else "Save Changes")
        }
    }
}
