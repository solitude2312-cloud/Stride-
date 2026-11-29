package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupManager
import com.example.data.BadgeEntity
import com.example.data.CharacterPackEntity
import com.example.data.DailyActivityEntity
import com.example.data.DemoSeeder
import com.example.data.ProofHashEntity
import com.example.data.StrideDatabase
import com.example.data.TaskEntity
import com.example.data.UserPreferencesRepository
import com.example.domain.BadgeId
import com.example.domain.CharacterPack
import com.example.domain.CharacterTrigger
import com.example.domain.DailyActivitySummary
import com.example.domain.LevelUpEvent
import com.example.domain.LocalCharacterTemplates
import com.example.domain.MonologueEngine
import com.example.domain.MonologueEvent
import com.example.domain.ProgressionEngine
import com.example.domain.ShieldAbsorbEvent
import com.example.domain.StrideTask
import com.example.domain.TaskCategory
import com.example.domain.TaskStatus
import com.example.domain.TimeUtils
import com.example.domain.UnlockedBadge
import com.example.domain.UserProgress
import com.example.domain.WidgetSize
import com.example.domain.WidgetSlot
import com.example.domain.WidgetType
import com.example.notifications.TaskReminderScheduler
import com.example.system.AiCharacterGenerator
import com.example.system.ProofImageProcessor
import com.example.system.ProofValidationResult
import com.example.system.ShareCardRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface CharacterGenState {
    data object Idle : CharacterGenState
    data object Loading : CharacterGenState
    data class Success(val packName: String) : CharacterGenState
    data class Error(val message: String) : CharacterGenState
}

data class StrideUiState(
    val progress: UserProgress = UserProgress(),
    val character: CharacterPack = LocalCharacterTemplates.defaultSeedPack(),
    val tasks: List<StrideTask> = emptyList(),
    val dailySummaries: List<DailyActivitySummary> = emptyList(),
    val badges: List<UnlockedBadge> = emptyList(),
    val widgets: List<WidgetSlot> = UserPreferencesRepository.defaultWidgets(),
    val currentMonologue: MonologueEvent = MonologueEvent(
        text = "Ready when you are. Pick a block, stay honest with the clock, and build momentum.",
        trigger = CharacterTrigger.TASK_START
    ),
    val nowUtc: Long = System.currentTimeMillis(),
    val shieldAbsorbEvent: ShieldAbsorbEvent? = null,
    val levelUpEvent: LevelUpEvent? = null,
    val statusMessage: String? = null,
    val lowStorageWarning: Boolean = false
)

class StrideViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = StrideDatabase.getInstance(appContext)
    private val prefs = UserPreferencesRepository(appContext)
    private val aiGenerator = AiCharacterGenerator()

    private val _nowUtc = MutableStateFlow(System.currentTimeMillis())
    private val _monologue = MutableStateFlow(
        MonologueEvent(
            text = "Day 5 cadence locked in. Start your next block whenever the window opens.",
            trigger = CharacterTrigger.TASK_START
        )
    )
    private val _characterGenState = MutableStateFlow<CharacterGenState>(CharacterGenState.Idle)
    val characterGenState: StateFlow<CharacterGenState> = _characterGenState.asStateFlow()

    private val _shieldAbsorbEvent = MutableStateFlow<ShieldAbsorbEvent?>(null)
    private val _levelUpEvent = MutableStateFlow<LevelUpEvent?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _lowStorageWarning = MutableStateFlow(false)

    private val firedHalfwayTaskIds = mutableSetOf<Long>()
    private val firedFiveMinTaskIds = mutableSetOf<Long>()

    private data class EphemeralEvents(
        val monologue: MonologueEvent,
        val nowUtc: Long,
        val shieldAbsorb: ShieldAbsorbEvent?,
        val levelUp: LevelUpEvent?,
        val statusMessage: String?,
        val lowStorage: Boolean
    )

    private val ephemeralFlow = combine(
        _monologue,
        _nowUtc,
        _shieldAbsorbEvent,
        _levelUpEvent,
        _statusMessage
    ) { mono, now, absorb, lvlUp, msg ->
        EphemeralEvents(mono, now, absorb, lvlUp, msg, _lowStorageWarning.value)
    }

    private data class PersistenceBundle(
        val progress: UserProgress,
        val character: CharacterPack,
        val tasks: List<StrideTask>,
        val daily: List<DailyActivitySummary>,
        val badges: List<UnlockedBadge>,
        val widgets: List<WidgetSlot>
    )

    private val persistenceFlow = combine(
        prefs.progressFlow,
        db.characterPackDao().observeActivePack(),
        db.taskDao().observeAllTasks(),
        db.dailyActivityDao().observeAll(),
        db.badgeDao().observeAll(),
        prefs.widgetsFlow
    ) { values ->
        val progress = values[0] as UserProgress
        val packEntity = values[1] as CharacterPackEntity?
        @Suppress("UNCHECKED_CAST")
        val taskEntities = values[2] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val dailyEntities = values[3] as List<DailyActivityEntity>
        @Suppress("UNCHECKED_CAST")
        val badgeEntities = values[4] as List<BadgeEntity>
        @Suppress("UNCHECKED_CAST")
        val widgets = values[5] as List<WidgetSlot>

        PersistenceBundle(
            progress = progress,
            character = packEntity?.toDomain() ?: LocalCharacterTemplates.defaultSeedPack(),
            tasks = taskEntities.map { it.toDomain() },
            daily = dailyEntities.map { it.toDomain() },
            badges = badgeEntities.mapNotNull { it.toDomain() },
            widgets = widgets
        )
    }

    val uiState: StateFlow<StrideUiState> = combine(persistenceFlow, ephemeralFlow) { data, events ->
        StrideUiState(
            progress = data.progress,
            character = data.character,
            tasks = data.tasks,
            dailySummaries = data.daily,
            badges = data.badges,
            widgets = data.widgets,
            currentMonologue = events.monologue,
            nowUtc = events.nowUtc,
            shieldAbsorbEvent = events.shieldAbsorb,
            levelUpEvent = events.levelUp,
            statusMessage = events.statusMessage,
            lowStorageWarning = events.lowStorage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StrideUiState()
    )

    init {
        viewModelScope.launch {
            DemoSeeder.seedIfFirstLaunch(db, prefs)
            _lowStorageWarning.value = ProofImageProcessor.isLowStorage(appContext)
            evaluateStateAndDeadlines(System.currentTimeMillis())

            // Initial greeting monologue if returning after absence
            val progress = prefs.getProgressSync()
            val pack = db.characterPackDao().getActivePackSync()?.toDomain()
                ?: LocalCharacterTemplates.defaultSeedPack()
            val today = TimeUtils.todayLocalDateKey()
            val last = progress.lastCompletedDateKey
            if (last != null && TimeUtils.daysBetween(last, today) >= 2) {
                triggerMonologue(pack, progress, CharacterTrigger.RETURN_AFTER_ABSENCE)
            }
        }

        // Live 1-second clock ticker for active countdowns & deadline transitions
        viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                _nowUtc.value = now
                evaluateStateAndDeadlines(now)
            }
        }
    }

    private suspend fun evaluateStateAndDeadlines(nowUtc: Long) {
        val todayKey = TimeUtils.todayLocalDateKey(nowUtc)
        var progress = prefs.getProgressSync()
        val pack = db.characterPackDao().getActivePackSync()?.toDomain()
            ?: LocalCharacterTemplates.defaultSeedPack()
        val tasks = db.taskDao().getAllTasksSync().map { it.toDomain() }
        val completedDates = tasks.filter { it.status == TaskStatus.COMPLETED }.map { it.localDateKey }.toSet()

        // 1. Calendar day rollover check
        if (progress.lastEvaluatedDateKey != todayKey) {
            val prevStreak = progress.dailyStreak
            val rolled = ProgressionEngine.evaluateCalendarRollover(progress, todayKey, completedDates)
            if (rolled != progress) {
                prefs.saveProgress(rolled)
                progress = rolled
                if (prevStreak > 0 && rolled.dailyStreak == 0) {
                    triggerMonologue(pack, rolled, CharacterTrigger.SHIELD_BREAK)
                }
            }
        }

        // 2. Active task halfway & 5-minute monologues
        for (task in tasks) {
            if (task.status == TaskStatus.ACTIVE && task.actualStartUtc != null) {
                val totalPlannedSec = (task.plannedMinutes * 60L).coerceAtLeast(60L)
                val elapsedSec = ((nowUtc - task.actualStartUtc) / 1000L).coerceAtLeast(0L)
                val remainingSec = ((task.effectiveEndUtc - nowUtc) / 1000L).coerceAtLeast(0L)

                if (elapsedSec >= totalPlannedSec / 2 && firedHalfwayTaskIds.add(task.id)) {
                    triggerMonologue(pack, progress, CharacterTrigger.HALFWAY, task.category, task.title)
                }
                if (remainingSec in 1L..300L && firedFiveMinTaskIds.add(task.id)) {
                    triggerMonologue(pack, progress, CharacterTrigger.FIVE_MIN_LEFT, task.category, task.title)
                }
            }

            // 3. Deadline expiration checks
            if ((task.status == TaskStatus.SCHEDULED || task.status == TaskStatus.ACTIVE) &&
                nowUtc > task.effectiveEndUtc
            ) {
                if (task.extendedMinutes == 0) {
                    // Transition to Overdue (eligible for 1 extension)
                    val overdueTask = task.copy(status = TaskStatus.OVERDUE)
                    db.taskDao().updateTask(TaskEntity.fromDomain(overdueTask))
                    triggerMonologue(pack, progress, CharacterTrigger.OVERDUE, task.category, task.title)
                } else {
                    // Extension already used and expired -> Missed
                    processTaskMissed(task, progress, pack)
                    progress = prefs.getProgressSync()
                }
            } else if (task.status == TaskStatus.OVERDUE) {
                // If an un-extended overdue task is from a previous calendar day (> 4h past deadline), mark missed automatically
                if (task.extendedMinutes > 0 && nowUtc > task.effectiveEndUtc) {
                    processTaskMissed(task, progress, pack)
                    progress = prefs.getProgressSync()
                } else if (task.localDateKey != todayKey && nowUtc > task.effectiveEndUtc + 4 * 3_600_000L) {
                    processTaskMissed(task, progress, pack)
                    progress = prefs.getProgressSync()
                }
            }
        }
    }

    private suspend fun processTaskMissed(
        task: StrideTask,
        currentProgress: UserProgress,
        pack: CharacterPack
    ) {
        val outcome = ProgressionEngine.applyTaskMissed(currentProgress, task)
        val (comment, recent) = MonologueEngine.pickLine(
            pack = pack,
            trigger = CharacterTrigger.MISSED,
            category = task.category,
            taskTitle = task.title,
            progress = outcome.updatedProgress,
            recentLines = prefs.getRecentLinesSync()
        )
        prefs.saveRecentLines(recent)

        val missedTask = task.copy(
            status = TaskStatus.MISSED,
            xpDelta = outcome.xpLost.negate(),
            hpDelta = -outcome.hpLost,
            spDelta = -outcome.shieldAbsorbed,
            characterComment = comment
        )
        db.taskDao().updateTask(TaskEntity.fromDomain(missedTask))
        prefs.saveProgress(outcome.updatedProgress)
        TaskReminderScheduler.cancelForTask(appContext, task.id)

        // Update daily missed counter
        val existingDaily = db.dailyActivityDao().getByDateKey(task.localDateKey)
        db.dailyActivityDao().upsert(
            DailyActivityEntity(
                localDateKey = task.localDateKey,
                completionsCount = existingDaily?.completionsCount ?: 0,
                missedCount = (existingDaily?.missedCount ?: 0) + 1,
                academicsMinutes = existingDaily?.academicsMinutes ?: 0,
                sportsMinutes = existingDaily?.sportsMinutes ?: 0,
                healthMinutes = existingDaily?.healthMinutes ?: 0
            )
        )

        if (outcome.shieldAbsorbed > 0) {
            _shieldAbsorbEvent.value = ShieldAbsorbEvent(
                absorbed = outcome.shieldAbsorbed,
                hpOverflowDamage = outcome.hpLost
            )
        }

        val followTrigger = when {
            outcome.enteredDownState -> CharacterTrigger.HP_ZERO
            outcome.shieldBroken -> CharacterTrigger.SHIELD_BREAK
            outcome.updatedProgress.hp <= 50 && outcome.hpLost > 0 -> CharacterTrigger.HP_LOW
            outcome.hpLost > 0 -> CharacterTrigger.HP_LOSS
            outcome.shieldAbsorbed > 0 -> CharacterTrigger.SHIELD_ABSORB
            else -> CharacterTrigger.MISSED
        }
        triggerMonologue(pack, outcome.updatedProgress, followTrigger, task.category, task.title)
    }

    fun forfeitOverdueTask(taskId: Long) {
        viewModelScope.launch {
            val task = db.taskDao().getTaskById(taskId)?.toDomain() ?: return@launch
            if (task.status != TaskStatus.OVERDUE) return@launch
            val progress = prefs.getProgressSync()
            val pack = db.characterPackDao().getActivePackSync()?.toDomain()
                ?: LocalCharacterTemplates.defaultSeedPack()
            processTaskMissed(task, progress, pack)
        }
    }

    suspend fun createOrUpdateTask(
        editingTaskId: Long?,
        title: String,
        category: TaskCategory,
        startUtc: Long,
        endUtc: Long,
        notes: String
    ): Result<Long> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Task title cannot be empty."))
        }
        if (endUtc <= startUtc) {
            return Result.failure(IllegalArgumentException("End time must be after start time."))
        }

        val existingTasks = db.taskDao().getAllTasksSync().map { it.toDomain() }
        if (editingTaskId != null) {
            val existing = existingTasks.firstOrNull { it.id == editingTaskId }
            if (existing != null && existing.status != TaskStatus.SCHEDULED) {
                return Result.failure(IllegalStateException("Edits are locked once a task becomes ${existing.status.name.lowercase()}."))
            }
        }

        // Check overlap within same category
        val conflict = existingTasks.firstOrNull { other ->
            other.id != editingTaskId &&
                other.category == category &&
                other.status != TaskStatus.MISSED &&
                startUtc < other.effectiveEndUtc &&
                endUtc > other.scheduledStartUtc
        }
        if (conflict != null) {
            return Result.failure(
                IllegalStateException(
                    "Overlaps with '${conflict.title}' (${TimeUtils.formatClockTime(conflict.scheduledStartUtc)}-${TimeUtils.formatClockTime(conflict.effectiveEndUtc)}) in ${category.label}."
                )
            )
        }

        val offsetSec = TimeUtils.currentZoneOffsetSeconds(startUtc)
        val localDateKey = TimeUtils.toLocalDateKey(startUtc, offsetSec)
        val entity = TaskEntity(
            id = editingTaskId ?: 0L,
            title = cleanTitle,
            categoryKey = category.key,
            notes = notes.trim(),
            scheduledStartUtc = startUtc,
            scheduledEndUtc = endUtc,
            zoneOffsetSeconds = offsetSec,
            localDateKey = localDateKey,
            statusName = TaskStatus.SCHEDULED.name
        )
        val savedId = if (editingTaskId != null) {
            db.taskDao().updateTask(entity)
            editingTaskId
        } else {
            db.taskDao().insertTask(entity)
        }

        val savedDomain = entity.copy(id = savedId).toDomain()
        TaskReminderScheduler.scheduleForTask(appContext, savedDomain)
        return Result.success(savedId)
    }

    fun startTask(taskId: Long) {
        viewModelScope.launch {
            val task = db.taskDao().getTaskById(taskId)?.toDomain() ?: return@launch
            val now = System.currentTimeMillis()
            if (task.status != TaskStatus.SCHEDULED) {
                _statusMessage.value = "Task is already ${task.status.name.lowercase()}."
                return@launch
            }
            if (now < task.scheduledStartUtc) {
                _statusMessage.value = "Starts at ${TimeUtils.formatClockTime(task.scheduledStartUtc)}. Wait until scheduled start."
                return@launch
            }

            val updated = task.copy(
                status = TaskStatus.ACTIVE,
                actualStartUtc = now
            )
            db.taskDao().updateTask(TaskEntity.fromDomain(updated))

            val progress = prefs.getProgressSync()
            val pack = db.characterPackDao().getActivePackSync()?.toDomain()
                ?: LocalCharacterTemplates.defaultSeedPack()
            triggerMonologue(pack, progress, CharacterTrigger.TASK_START, task.category, task.title)
        }
    }

    fun extendTask(taskId: Long, extraMinutes: Int) {
        viewModelScope.launch {
            val task = db.taskDao().getTaskById(taskId)?.toDomain() ?: return@launch
            if (task.extendedMinutes > 0) {
                _statusMessage.value = "Only one extension is allowed per task."
                return@launch
            }
            if (task.status != TaskStatus.OVERDUE && task.status != TaskStatus.ACTIVE) {
                return@launch
            }
            val now = System.currentTimeMillis()
            // Shift effective end relative to max(scheduledEndUtc, now) so +15/+30/+60 always grants full runway
            val baseEnd = maxOf(task.scheduledEndUtc, now)
            val newEffectiveDiffMin = (((baseEnd + extraMinutes * 60_000L) - task.scheduledEndUtc) / 60_000L).toInt()
            val updated = task.copy(
                status = TaskStatus.ACTIVE,
                actualStartUtc = task.actualStartUtc ?: task.scheduledStartUtc,
                extendedMinutes = newEffectiveDiffMin.coerceAtLeast(extraMinutes)
            )
            db.taskDao().updateTask(TaskEntity.fromDomain(updated))
            TaskReminderScheduler.scheduleForTask(appContext, updated)

            val progress = prefs.getProgressSync()
            val pack = db.characterPackDao().getActivePackSync()?.toDomain()
                ?: LocalCharacterTemplates.defaultSeedPack()
            triggerMonologue(pack, progress, CharacterTrigger.EXTENDED, task.category, task.title)
            _statusMessage.value = "Extended by +${extraMinutes}m (earns 75% XP)."
        }
    }

    suspend fun attachProofImage(taskId: Long, uri: Uri): ProofValidationResult {
        val task = db.taskDao().getTaskById(taskId)?.toDomain()
            ?: return ProofValidationResult.Rejected("Task not found.")
        val existingHashes = db.proofHashDao().getAllSync()
        val result = ProofImageProcessor.processAndValidateProof(appContext, uri, existingHashes)

        if (result is ProofValidationResult.Valid) {
            _lowStorageWarning.value = result.lowStorageWarning
            val updated = task.copy(
                proofImagePath = result.savedPath,
                proofHashHex = result.hashHex
            )
            db.taskDao().updateTask(TaskEntity.fromDomain(updated))
            db.proofHashDao().insert(
                ProofHashEntity(
                    hashValue = result.hashValue,
                    hashHex = result.hashHex,
                    imagePath = result.savedPath,
                    taskId = taskId,
                    createdAtUtc = System.currentTimeMillis()
                )
            )
        }
        return result
    }

    fun completeTaskWithProof(taskId: Long) {
        viewModelScope.launch {
            val task = db.taskDao().getTaskById(taskId)?.toDomain() ?: return@launch
            val now = System.currentTimeMillis()

            if (task.proofImagePath.isNullOrBlank()) {
                _statusMessage.value = "Proof required: attach a photo or screenshot first."
                return@launch
            }
            if (!ProgressionEngine.hasMinimumCompletionDuration(task, now)) {
                val requiredMin = kotlin.math.ceil(task.plannedMinutes * ProgressionEngine.COMPLETION_MIN_RATIO).toInt()
                _statusMessage.value = "At least 80% of planned time (${requiredMin}m) is required before completion."
                return@launch
            }

            val allTasks = db.taskDao().getAllTasksSync().map { it.toDomain() }
            val completedDateKeys = allTasks
                .filter { it.status == TaskStatus.COMPLETED }
                .map { it.localDateKey }
                .toSet()

            val completionDateKey = TimeUtils.todayLocalDateKey(now)
            val currentProgress = prefs.getProgressSync()
            val pack = db.characterPackDao().getActivePackSync()?.toDomain()
                ?: LocalCharacterTemplates.defaultSeedPack()

            val outcome = ProgressionEngine.applyTaskCompletion(
                progress = currentProgress,
                task = task,
                completionDateKey = completionDateKey,
                allCompletedDateKeys = completedDateKeys
            )

            val (comment, recent) = MonologueEngine.pickLine(
                pack = pack,
                trigger = CharacterTrigger.COMPLETED,
                category = task.category,
                taskTitle = task.title,
                progress = outcome.updatedProgress,
                recentLines = prefs.getRecentLinesSync()
            )
            prefs.saveRecentLines(recent)

            val completedTask = task.copy(
                status = TaskStatus.COMPLETED,
                actualEndUtc = now,
                xpDelta = outcome.xpGained,
                hpDelta = outcome.hpDelta,
                spDelta = outcome.spDelta,
                characterComment = comment
            )
            db.taskDao().updateTask(TaskEntity.fromDomain(completedTask))
            TaskReminderScheduler.cancelForTask(appContext, taskId)

            // Update Daily Activity log
            val existingDaily = db.dailyActivityDao().getByDateKey(completionDateKey)
            val addedMin = task.actualDurationMinutes.coerceAtLeast(1)
            db.dailyActivityDao().upsert(
                DailyActivityEntity(
                    localDateKey = completionDateKey,
                    completionsCount = (existingDaily?.completionsCount ?: 0) + 1,
                    missedCount = existingDaily?.missedCount ?: 0,
                    academicsMinutes = (existingDaily?.academicsMinutes ?: 0) + if (task.category == TaskCategory.ACADEMICS) addedMin else 0,
                    sportsMinutes = (existingDaily?.sportsMinutes ?: 0) + if (task.category == TaskCategory.SPORTS) addedMin else 0,
                    healthMinutes = (existingDaily?.healthMinutes ?: 0) + if (task.category == TaskCategory.HEALTH) addedMin else 0
                )
            )

            prefs.saveProgress(outcome.updatedProgress)

            // Evaluate & unlock badges
            val updatedTasks = allTasks.map { if (it.id == taskId) completedTask else it }
            val existingBadges = db.badgeDao().getAllSync().mapNotNull { it.toDomain() }
                .associate { it.badgeId to it.unlockedAtUtc }
            val newlyUnlocked = ProgressionEngine.evaluateBadges(outcome.updatedProgress, updatedTasks, existingBadges)
            newlyUnlocked.forEach { badgeId ->
                db.badgeDao().insert(BadgeEntity(badgeId.name, now))
            }

            if (outcome.leveledUp) {
                _levelUpEvent.value = LevelUpEvent(
                    newLevel = outcome.newOverallLevel,
                    newTitle = ProgressionEngine.titleForLevel(outcome.newOverallLevel),
                    hpRestored = true
                )
            }

            // Pick highest priority celebration monologue
            val celebTrigger = when {
                outcome.yearlyJustUnlocked -> CharacterTrigger.YEARLY_UNLOCK
                outcome.shieldBecameFull -> CharacterTrigger.SHIELD_FULL
                outcome.leveledUp -> CharacterTrigger.LEVEL_UP
                outcome.milestoneMonthly != null -> CharacterTrigger.STREAK_MONTHLY_MILESTONE
                outcome.milestoneWeekly != null -> CharacterTrigger.STREAK_WEEKLY_MILESTONE
                outcome.milestoneDaily != null -> CharacterTrigger.STREAK_DAILY_MILESTONE
                outcome.spDelta > 0 -> CharacterTrigger.SHIELD_GAIN
                else -> CharacterTrigger.COMPLETED
            }
            triggerMonologue(pack, outcome.updatedProgress, celebTrigger, task.category, task.title)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            TaskReminderScheduler.cancelForTask(appContext, taskId)
            db.proofHashDao().deleteByTaskId(taskId)
            db.taskDao().deleteById(taskId)
            _statusMessage.value = "Task deleted."
        }
    }

    fun generateCharacterOnline(personaPrompt: String) {
        viewModelScope.launch {
            if (personaPrompt.trim().isBlank()) {
                _characterGenState.value = CharacterGenState.Error("Describe your character's persona first.")
                return@launch
            }
            _characterGenState.value = CharacterGenState.Loading
            val result = aiGenerator.generateFromPersona(personaPrompt)
            result.onSuccess { newPack ->
                db.characterPackDao().upsertPack(CharacterPackEntity.fromDomain(newPack))
                val progress = prefs.getProgressSync().copy(onboardingCompleted = true)
                prefs.saveProgress(progress)
                prefs.saveRecentLines(emptyList())
                triggerMonologue(newPack, progress, CharacterTrigger.TASK_START)
                _characterGenState.value = CharacterGenState.Success(newPack.name)
            }.onFailure { err ->
                // Old pack stays untouched in Room
                _characterGenState.value = CharacterGenState.Error(
                    err.localizedMessage ?: "Online character generation failed. Check network and retry, or use a local template."
                )
            }
        }
    }

    fun applyOfflineFallbackCharacter(personaPrompt: String) {
        viewModelScope.launch {
            val pack = LocalCharacterTemplates.generateFallbackPack(personaPrompt)
            db.characterPackDao().upsertPack(CharacterPackEntity.fromDomain(pack))
            val progress = prefs.getProgressSync().copy(onboardingCompleted = true)
            prefs.saveProgress(progress)
            prefs.saveRecentLines(emptyList())
            triggerMonologue(pack, progress, CharacterTrigger.TASK_START)
            _characterGenState.value = CharacterGenState.Success(pack.name)
        }
    }

    fun resetCharacterGenState() {
        _characterGenState.value = CharacterGenState.Idle
    }

    fun toggleWidgetPin(type: WidgetType) {
        viewModelScope.launch {
            val updated = uiState.value.widgets.map {
                if (it.type == type) it.copy(pinnedOnHome = !it.pinnedOnHome) else it
            }
            prefs.saveWidgets(updated)
        }
    }

    fun cycleWidgetSize(type: WidgetType) {
        viewModelScope.launch {
            val updated = uiState.value.widgets.map { slot ->
                if (slot.type == type) {
                    val next = when (slot.size) {
                        WidgetSize.SMALL -> WidgetSize.WIDE
                        WidgetSize.WIDE -> WidgetSize.LARGE
                        WidgetSize.LARGE -> WidgetSize.SMALL
                    }
                    slot.copy(size = next)
                } else slot
            }
            prefs.saveWidgets(updated)
        }
    }

    fun moveWidget(type: WidgetType, delta: Int) {
        viewModelScope.launch {
            val current = uiState.value.widgets.sortedBy { it.orderIndex }.toMutableList()
            val idx = current.indexOfFirst { it.type == type }
            if (idx < 0) return@launch
            val target = (idx + delta).coerceIn(0, current.lastIndex)
            if (idx == target) return@launch
            val item = current.removeAt(idx)
            current.add(target, item)
            val reindexed = current.mapIndexed { index, slot -> slot.copy(orderIndex = index) }
            prefs.saveWidgets(reindexed)
        }
    }

    fun toggleYearlyTheme(enabled: Boolean) {
        viewModelScope.launch {
            val p = prefs.getProgressSync()
            if (p.yearlyThemeUnlocked) {
                prefs.saveProgress(p.copy(yearlyThemeEnabled = enabled))
            }
        }
    }

    fun shareCard(context: android.content.Context, widgetType: WidgetType?) {
        viewModelScope.launch {
            val s = uiState.value
            ShareCardRenderer.shareWidgetCard(
                context = context,
                widgetType = widgetType,
                progress = s.progress,
                character = s.character,
                tasks = s.tasks,
                dailySummaries = s.dailySummaries
            )
        }
    }

    suspend fun exportBackupJson(): String = BackupManager.exportJson(db, prefs)

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            BackupManager.importJson(json, db, prefs)
                .onSuccess { count ->
                    _statusMessage.value = "Restored backup ($count tasks)."
                }
                .onFailure { err ->
                    _statusMessage.value = "Invalid backup file: ${err.localizedMessage}"
                }
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            DemoSeeder.clearDemoData(db, prefs)
            _statusMessage.value = "Demo data cleared. Ready for your real schedule."
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            DemoSeeder.clearAllData(db, prefs)
            _statusMessage.value = "All data wiped."
        }
    }

    fun dismissShieldAbsorbEvent() {
        _shieldAbsorbEvent.value = null
    }

    fun dismissLevelUpEvent() {
        _levelUpEvent.value = null
    }

    fun dismissStatusMessage() {
        _statusMessage.value = null
    }

    fun refreshMonologue(trigger: CharacterTrigger = CharacterTrigger.TASK_START) {
        viewModelScope.launch {
            val s = uiState.value
            triggerMonologue(s.character, s.progress, trigger)
        }
    }

    private suspend fun triggerMonologue(
        pack: CharacterPack,
        progress: UserProgress,
        trigger: CharacterTrigger,
        category: TaskCategory? = null,
        taskTitle: String = "your session"
    ) {
        val recent = prefs.getRecentLinesSync()
        val (line, updatedRecent) = MonologueEngine.pickLine(
            pack = pack,
            trigger = trigger,
            category = category,
            taskTitle = taskTitle,
            progress = progress,
            recentLines = recent
        )
        prefs.saveRecentLines(updatedRecent)
        _monologue.value = MonologueEvent(text = line, trigger = trigger)
    }
}
