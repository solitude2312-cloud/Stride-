package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.BadgeId
import com.example.domain.ProgressionEngine
import com.example.ui.StrideUiState
import com.example.ui.components.BigIntXpText
import com.example.ui.components.CharacterAvatar
import com.example.ui.theme.StrideTheme
import kotlinx.coroutines.launch
import java.math.BigInteger

@Composable
fun ProfileScreen(
    state: StrideUiState,
    onOpenOnboarding: () -> Unit,
    onToggleYearlyTheme: (Boolean) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onClearDemoData: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onImportJson(content)
            }
        }
    }

    val unlockedMap = remember(state.badges) {
        state.badges.associate { it.badgeId to it.unlockedAtUtc }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Athlete Profile", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        }

        // Character Companion Card + Regenerate
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CharacterAvatar(state.character.avatarStyleId, state.character.paletteId, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.character.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(state.character.tagline, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenOnboarding,
                    modifier = Modifier.fillMaxWidth().testTag("regenerate_character_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Regenerate Companion (Online)")
                }
            }
        }

        // Level Tracks (tap XP to view exact BigInt)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("LEVEL TRACKS (TAP XP FOR EXACT VALUE)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                LevelTrackRow("Overall", state.progress.overallXp, colors.primaryAccent, showTitle = true)
                LevelTrackRow("Academics", state.progress.academicsXp, colors.academics)
                LevelTrackRow("Sports", state.progress.sportsXp, colors.sports)
                LevelTrackRow("Health", state.progress.healthXp, colors.health)
            }
        }

        // Streaks & Yearly Tier
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("STREAKS & YEARLY TIER", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Text(
                    "Daily: ${state.progress.dailyStreak}d (Best ${state.progress.bestDailyStreak}d) · Weekly: ${state.progress.weeklyStreak}w · Monthly: ${state.progress.monthlyStreak}m",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                val yearlyLabel = if (state.progress.yearlyLevel >= 1) {
                    "${ProgressionEngine.titleForYearlyLevel(state.progress.yearlyLevel)} (+${ProgressionEngine.yearlyBonusPercent(state.progress.yearlyLevel)}% XP)"
                } else {
                    "${state.progress.yearlyDaysAccumulated % 365} / 365 days toward Year 1"
                }
                Text(yearlyLabel, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryAccent)

                if (state.progress.yearlyThemeUnlocked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Yearly Prestige Theme", style = MaterialTheme.typography.titleMedium, color = colors.primaryAccent)
                        Switch(
                            checked = state.progress.yearlyThemeEnabled,
                            onCheckedChange = onToggleYearlyTheme
                        )
                    }
                }
            }
        }

        // 10 Achievement Badges
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val unlockedCount = unlockedMap.size
                Text("BADGES ($unlockedCount / ${BadgeId.entries.size})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                BadgeId.entries.forEach { badge ->
                    val unlocked = unlockedMap.containsKey(badge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.background)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (unlocked) colors.primaryAccent else colors.textTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(badge.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) colors.textPrimary else colors.textSecondary)
                            Text(badge.description, style = MaterialTheme.typography.bodyMedium, color = colors.textTertiary)
                        }
                    }
                }
            }
        }

        // Backup, Demo & Reset Settings
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("DATA BACKUP & SETTINGS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("stride_backup_${System.currentTimeMillis()}.json") },
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("import_backup_button")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
                if (state.progress.demoSeedActive) {
                    OutlinedButton(
                        onClick = onClearDemoData,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Demo Data Only")
                    }
                }
                Button(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.hpRed.copy(alpha = 0.2f), contentColor = colors.hpRed),
                    modifier = Modifier.fillMaxWidth().testTag("clear_all_data_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear All Data")
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Stride Data?") },
            text = { Text("This deletes all tasks, proof logs, streaks, XP, and badges locally. Export a JSON backup first if you want to keep a copy.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.hpRed)
                ) {
                    Text("Wipe Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LevelTrackRow(
    name: String,
    xp: BigInteger,
    accent: Color,
    showTitle: Boolean = false
) {
    val colors = StrideTheme.colors
    val lvl = ProgressionEngine.levelFromXp(xp)
    val frac = ProgressionEngine.levelProgressFraction(xp)
    val titleSuffix = if (showTitle) " · ${ProgressionEngine.titleForLevel(lvl)}" else ""

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$name · Lvl $lvl$titleSuffix", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            BigIntXpText(xp = xp, prefix = "", color = accent)
        }
        LinearProgressIndicator(
            progress = { frac },
            color = accent,
            trackColor = colors.background,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}
