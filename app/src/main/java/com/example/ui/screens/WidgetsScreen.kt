package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.WidgetType
import com.example.ui.StrideUiState
import com.example.ui.components.StrideWidgetCard
import com.example.ui.theme.StrideTheme

@Composable
fun WidgetsScreen(
    state: StrideUiState,
    onTogglePin: (WidgetType) -> Unit,
    onCycleSize: (WidgetType) -> Unit,
    onMoveWidget: (WidgetType, Int) -> Unit,
    onShareCard: (android.content.Context, WidgetType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val context = LocalContext.current
    val sorted = state.widgets.sortedBy { it.orderIndex }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Widgets & Share Cards", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Resize, reorder, pin to Home, or export any card as a PNG.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onShareCard(context, null) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_profile_card_button")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share Combined Profile PNG Card")
            }
        }

        itemsIndexed(sorted, key = { _, slot -> slot.type.name }) { idx, slot ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(10.dp)
            ) {
                StrideWidgetCard(
                    slot = slot,
                    progress = state.progress,
                    character = state.character,
                    tasks = state.tasks,
                    dailySummaries = state.dailySummaries,
                    onShareClick = { onShareCard(context, slot.type) }
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { onTogglePin(slot.type) }) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = null,
                                tint = if (slot.pinnedOnHome) colors.primaryAccent else colors.textTertiary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (slot.pinnedOnHome) "Pinned" else "Pin")
                        }
                        OutlinedButton(onClick = { onCycleSize(slot.type) }) {
                            Text(slot.size.label)
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { onMoveWidget(slot.type, -1) },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = colors.textSecondary)
                        }
                        IconButton(
                            onClick = { onMoveWidget(slot.type, 1) },
                            enabled = idx < sorted.lastIndex
                        ) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
