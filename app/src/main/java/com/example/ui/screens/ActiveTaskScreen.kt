package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.domain.ProgressionEngine
import com.example.domain.StrideTask
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.system.ProofImageProcessor
import com.example.system.ProofValidationResult
import com.example.ui.StrideUiState
import com.example.ui.components.MonologueBox
import com.example.ui.theme.StrideTheme
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ActiveTaskScreen(
    task: StrideTask?,
    state: StrideUiState,
    onStartTask: (Long) -> Unit,
    onAttachProof: suspend (Long, Uri) -> ProofValidationResult,
    onCompleteTask: (Long) -> Unit,
    onExtendTask: (Long, Int) -> Unit,
    onForfeitTask: (Long) -> Unit,
    onRefreshMonologue: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StrideTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var proofError by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    if (task == null) {
        Box(modifier = modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Task not found", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onBack) { Text("Back to Home") }
            }
        }
        return
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val res = onAttachProof(task.id, uri)) {
                    is ProofValidationResult.Valid -> {
                        proofError = null
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    is ProofValidationResult.Rejected -> {
                        proofError = res.reason
                    }
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                when (val res = onAttachProof(task.id, uri)) {
                    is ProofValidationResult.Valid -> {
                        proofError = null
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    is ProofValidationResult.Rejected -> {
                        proofError = res.reason
                    }
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = ProofImageProcessor.createTempCameraUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            proofError = "Camera permission denied. You can still upload a screenshot via Photo Picker."
        }
    }

    val now = state.nowUtc
    val remainingSec = ((task.effectiveEndUtc - now) / 1000L).coerceAtLeast(0L)
    val plannedSec = (task.plannedMinutes * 60L).coerceAtLeast(60L)
    val elapsedSec = if (task.actualStartUtc != null) {
        ((now - task.actualStartUtc) / 1000L).coerceAtLeast(0L)
    } else 0L
    val progressRatio = (elapsedSec.toFloat() / plannedSec.toFloat()).coerceIn(0f, 1f)
    val minMet = ProgressionEngine.hasMinimumCompletionDuration(task, now)
    val requiredSec = (plannedSec * ProgressionEngine.COMPLETION_MIN_RATIO).toLong()
    val secondsToMin = (requiredSec - elapsedSec).coerceAtLeast(0L)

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
            Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text("${task.category.label} · ${task.status.name}", style = MaterialTheme.typography.labelMedium, color = colors.secondaryAccent)
            }
        }

        Spacer(Modifier.height(20.dp))

        // Live Countdown Ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            val ringColor = when (task.status) {
                TaskStatus.OVERDUE -> colors.hpAmber
                TaskStatus.COMPLETED -> colors.hpGreen
                TaskStatus.MISSED -> colors.hpRed
                else -> colors.secondaryAccent
            }
            Canvas(modifier = Modifier.size(200.dp)) {
                drawArc(colors.card, 0f, 360f, false, style = Stroke(14.dp.toPx()))
                drawArc(ringColor, -90f, 360f * progressRatio, false, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (task.status == TaskStatus.OVERDUE) "OVERDUE" else TimeUtils.formatCountdown(remainingSec),
                    style = MaterialTheme.typography.displayLarge,
                    color = if (task.status == TaskStatus.OVERDUE) colors.hpAmber else colors.textPrimary,
                    modifier = Modifier.testTag("active_countdown_text")
                )
                Text(
                    text = "Elapsed ${TimeUtils.formatCountdown(elapsedSec)} / ${task.plannedMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                if (task.extendedMinutes > 0) {
                    Text(
                        text = "Extended (+${task.extendedMinutes}m · 75% XP)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.hpAmber
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        MonologueBox(
            character = state.character,
            mood = state.progress.mood,
            monologueText = state.currentMonologue.text,
            onTapCycle = onRefreshMonologue
        )

        Spacer(Modifier.height(16.dp))

        if (task.status == TaskStatus.SCHEDULED) {
            val canStart = now >= task.scheduledStartUtc
            Button(
                onClick = { onStartTask(task.id) },
                enabled = canStart,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("active_start_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (canStart) "Start Session Timer" else "Available at ${TimeUtils.formatClockTime(task.scheduledStartUtc)}")
            }
        }

        if (task.status == TaskStatus.ACTIVE || task.status == TaskStatus.OVERDUE) {
            // Proof Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("PROOF VERIFICATION (REQUIRED)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Attach a fresh camera photo or screenshot of your work (compressed locally to <=800px, duplicate hashes rejected). Timer alone never completes a task.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val (uri, _) = ProofImageProcessor.createTempCameraUri(context)
                                pendingCameraUri = uri
                                takePictureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("camera_proof_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("picker_proof_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Screenshot")
                    }
                }

                if (proofError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(proofError!!, style = MaterialTheme.typography.bodyMedium, color = colors.hpRed)
                }

                if (!task.proofImagePath.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    AsyncImage(
                        model = File(task.proofImagePath),
                        contentDescription = "Attached task proof",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Proof verified & compressed (aHash ${task.proofHashHex})", style = MaterialTheme.typography.labelSmall, color = colors.hpGreen)
                }

                Spacer(Modifier.height(14.dp))

                val canComplete = !task.proofImagePath.isNullOrBlank() && minMet
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCompleteTask(task.id)
                    },
                    enabled = canComplete,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.hpGreen, contentColor = colors.background),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("complete_task_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            task.proofImagePath.isNullOrBlank() -> "Attach Proof to Complete"
                            !minMet -> "80% Time Gate (${TimeUtils.formatCountdown(secondsToMin)} left)"
                            else -> "Complete & Claim XP"
                        }
                    )
                }
            }

            if (task.status == TaskStatus.OVERDUE) {
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.hpAmber.copy(alpha = 0.12f))
                        .border(1.dp, colors.hpAmber.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (task.extendedMinutes == 0) "One Extension Available (75% XP)" else "Extension Used — Submit Proof Now",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.hpAmber
                    )
                    Spacer(Modifier.height(8.dp))
                    if (task.extendedMinutes == 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { mins ->
                                OutlinedButton(
                                    onClick = { onExtendTask(task.id, mins) },
                                    modifier = Modifier.weight(1f).testTag("extend_${mins}_button")
                                ) {
                                    Text("+${mins}m")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = { onForfeitTask(task.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mark as Missed", color = colors.hpRed)
                    }
                }
            }
        }
    }
}
