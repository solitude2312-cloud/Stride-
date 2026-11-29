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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CharacterPack
import com.example.ui.CharacterGenState
import com.example.ui.components.CharacterAvatar
import com.example.ui.theme.StrideTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    currentCharacter: CharacterPack,
    genState: CharacterGenState,
    onGenerateOnline: (String) -> Unit,
    onUseOfflineFallback: (String) -> Unit,
    onDone: () -> Unit,
    onResetGenState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val haptic = LocalHapticFeedback.current
    var personaText by remember { mutableStateOf(currentCharacter.personaPrompt.take(500)) }

    LaunchedEffect(Unit) {
        onResetGenState()
    }

    val presets = listOf(
        "Veteran marathon pacer: dry humor, obsessive about splits, calm when plans break.",
        "Archivist scholar: poetic, disciplined, treats every study block like building a library.",
        "Mission flight director: crisp telemetry voice, stoic under pressure, zero-drama check-ins."
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDone, modifier = Modifier.testTag("onboarding_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Persona Companion",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Describe who narrates your daily Stride logs—their tone, background, and speech style. One online call builds a full 160+ line offline pack.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = personaText,
            onValueChange = { if (it.length <= 500) personaText = it },
            label = { Text("Character Persona (max 500 chars)") },
            supportingText = { Text("${personaText.length} / 500") },
            minLines = 4,
            maxLines = 6,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("persona_input")
        )

        Spacer(Modifier.height(10.dp))

        Text("Quick Archetypes", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEachIndexed { idx, preset ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            personaText = preset
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = listOf("Marathon Pacer", "Archivist Scholar", "Flight Director")[idx],
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        val isLoading = genState is CharacterGenState.Loading
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onGenerateOnline(personaText)
            },
            enabled = !isLoading && personaText.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("generate_character_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colors.textPrimary
                )
                Spacer(Modifier.width(10.dp))
                Text("Generating Offline Character Pack...")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate Character (Online)")
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onUseOfflineFallback(personaText)
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("offline_fallback_button")
        ) {
            Icon(Icons.Filled.OfflineBolt, contentDescription = null, tint = colors.secondaryAccent)
            Spacer(Modifier.width(8.dp))
            Text("Use Local Offline Template", color = colors.textPrimary)
        }

        if (genState is CharacterGenState.Error) {
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.hpRed.copy(alpha = 0.14f))
                    .border(1.dp, colors.hpRed.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text("Generation Failed — Previous Pack Preserved", style = MaterialTheme.typography.titleMedium, color = colors.hpRed)
                Spacer(Modifier.height(4.dp))
                Text(genState.message, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
        }

        if (genState is CharacterGenState.Success) {
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.hpGreen.copy(alpha = 0.14f))
                    .border(1.dp, colors.hpGreen.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text("${genState.packName} Ready Offline!", style = MaterialTheme.typography.titleMedium, color = colors.hpGreen)
                Spacer(Modifier.height(4.dp))
                Text("Saved locally to Room. All future monologues run 100% offline.", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
        }

        Spacer(Modifier.height(22.dp))

        // Active Character Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.card)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Text("ACTIVE COMPANION", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CharacterAvatar(currentCharacter.avatarStyleId, currentCharacter.paletteId, size = 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(currentCharacter.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(currentCharacter.tagline, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryAccent)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(currentCharacter.voiceNotes, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (currentCharacter.isAiGenerated) "Source: Gemini AI Pack (Cached Offline)" else "Source: Local Template Pack",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary
            )
        }
    }
}
