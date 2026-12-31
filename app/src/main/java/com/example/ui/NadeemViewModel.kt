package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.NadeemAiEngine
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.NadeemDatabase
import com.example.data.local.TaskEntity
import com.example.data.repository.NadeemRepository
import com.example.device.ActionExecutor
import com.example.device.MicDiagnosticResult
import com.example.device.MicDiagnostics
import com.example.device.MicHealthStatus
import com.example.device.SpeechOutcome
import com.example.device.VoiceController
import com.example.domain.NadeemActionType
import com.example.domain.ParsedNadeemCommand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "NadeemViewModel"

enum class AppScreen {
    HOME,
    TASKS,
    HISTORY
}

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Processing : AssistantUiState
    data class ActiveResult(
        val userInput: String,
        val command: ParsedNadeemCommand,
        val statusBadge: String
    ) : AssistantUiState

    data class Error(val message: String) : AssistantUiState
}

sealed interface MicTestUiState {
    data object Idle : MicTestUiState
    data class Testing(val liveLevel: Float) : MicTestUiState
    data class Completed(val result: MicDiagnosticResult) : MicTestUiState
}

sealed interface OneTimeEvent {
    data object LaunchGalleryPicker : OneTimeEvent
    data class ShowToast(val message: String) : OneTimeEvent
}

class NadeemViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: NadeemRepository
    private val aiEngine = NadeemAiEngine()

    val voiceController: VoiceController

    val tasks: StateFlow<List<TaskEntity>>
    val history: StateFlow<List<CommandHistoryEntity>>

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _assistantState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val assistantState: StateFlow<AssistantUiState> = _assistantState.asStateFlow()

    private val _micTestState = MutableStateFlow<MicTestUiState>(MicTestUiState.Idle)
    val micTestState: StateFlow<MicTestUiState> = _micTestState.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _events = MutableSharedFlow<OneTimeEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<OneTimeEvent> = _events.asSharedFlow()

    val isListening: StateFlow<Boolean>
    val isContinuousActive: StateFlow<Boolean>
    val isSpeaking: StateFlow<Boolean>
    val partialText: StateFlow<String>
    val soundLevel: StateFlow<Float>
    val remainingSeconds: StateFlow<Int>
    val activeLocale: StateFlow<String>
    val voiceReplyEnabled: StateFlow<Boolean>

    private var micVerifiedWorking = false

    init {
        val db = NadeemDatabase.getInstance(application)
        repository = NadeemRepository(db.nadeemDao())

        tasks = repository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        history = repository.history.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        voiceController = VoiceController(
            context = application,
            onLiveTranscript = { liveText ->
                // Immediately display whatever is heard right inside the "اسأل نديم" input box
                _inputText.value = liveText
            },
            onInstantDispatchCheck = { partial ->
                tryInstantCommandFromSpeech(partial)
            },
            onFastExecuting = {
                if (_assistantState.value !is AssistantUiState.Processing) {
                    _assistantState.value = AssistantUiState.Processing
                }
            },
            onSpeechOutcome = { outcome -> handleSpeechOutcome(outcome) }
        )

        isListening = voiceController.isListening
        isContinuousActive = voiceController.isContinuousActive
        isSpeaking = voiceController.isSpeaking
        partialText = voiceController.partialText
        soundLevel = voiceController.soundLevel
        remainingSeconds = voiceController.remainingSeconds
        activeLocale = voiceController.activeLocale
        voiceReplyEnabled = voiceController.voiceReplyEnabled
    }

    /**
     * Zero-latency accelerator for direct app-launch commands spoken mid-sentence
     * (e.g. "افتح واتساب" fires immediately on the partial transcript without waiting).
     */
    private fun tryInstantCommandFromSpeech(rawText: String): Boolean {
        val normalized = rawText.trim().lowercase()
        if (normalized.isEmpty()) return false

        val matched = when {
            normalized.contains("افتح واتساب") ||
                normalized.contains("فتح واتساب") ||
                normalized.contains("افتح الواتساب") ||
                normalized.contains("واتس اب") ||
                normalized.contains("whatsapp") ->
                NadeemActionType.OPEN_WHATSAPP to "من عيوني، بفتحلك واتساب حالاً!"

            normalized.contains("افتح فيسبوك") ||
                normalized.contains("فتح فيسبوك") ||
                normalized.contains("افتح الفيس") ||
                normalized.contains("فيس بوك") ||
                normalized.contains("facebook") ->
                NadeemActionType.OPEN_FACEBOOK to "حاضر، بفتحلك فيسبوك حالاً!"

            normalized.contains("افتح يوتيوب") ||
                normalized.contains("فتح يوتيوب") ||
                normalized.contains("افتح اليوتيوب") ||
                normalized.contains("youtube") ->
                NadeemActionType.OPEN_YOUTUBE to "تمام، بفتحلك يوتيوب حالاً!"

            normalized.contains("افتح الكاميرا") ||
                normalized.contains("افتح كاميرا") ||
                normalized.contains("فتح الكاميرا") ||
                normalized.contains("open camera") ->
                NadeemActionType.OPEN_CAMERA to "حاضر، بفتحلك الكاميرا حالاً!"

            normalized.contains("افتح المعرض") ||
                normalized.contains("افتح معرض") ||
                normalized.contains("معرض الصور") ||
                normalized.contains("open gallery") ->
                NadeemActionType.OPEN_GALLERY to "حاضر، بفتحلك المعرض حالاً!"

            normalized.contains("افتح الخرائط") ||
                normalized.contains("افتح خرايط") ||
                normalized.contains("فتح الخرائط") ||
                normalized.contains("خرائط جوجل") ||
                normalized.contains("open maps") ->
                NadeemActionType.OPEN_MAPS to "من عيوني، بفتحلك الخرائط حالاً!"

            else -> null
        } ?: return false

        val (actionType, reply) = matched
        val cmd = ParsedNadeemCommand(actionType = actionType, arabicReply = reply)
        _inputText.value = rawText
        _assistantState.value = AssistantUiState.Processing

        viewModelScope.launch {
            executeParsedCommand(
                userInput = rawText,
                command = cmd,
                activeTasks = repository.getActiveTasksOnce()
            )
        }
        return true
    }

    private fun handleSpeechOutcome(outcome: SpeechOutcome) {
        when (outcome) {
            is SpeechOutcome.ExecuteDirect -> {
                if (outcome.instantMatched) return
                // Show immediately in "اسأل نديم" and execute directly without waiting
                _inputText.value = outcome.text
                submitCommand(outcome.text, allowWhenProcessing = true)
            }

            SpeechOutcome.SilentFinished -> {
                // Quietly return to ready state — never show an error if mic worked!
                if (_assistantState.value is AssistantUiState.Error) {
                    _assistantState.value = AssistantUiState.Idle
                }
            }

            is SpeechOutcome.HardFailure -> {
                // If mic already passed the test 100%, NEVER claim there is a mic problem
                if (!micVerifiedWorking) {
                    _assistantState.value = AssistantUiState.Error(outcome.message)
                }
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun updateInputText(text: String) {
        _inputText.value = text
    }

    fun toggleVoiceReply() {
        voiceController.toggleVoiceReply()
    }

    fun toggleListening() {
        if (voiceController.isListening.value || voiceController.isContinuousActive.value) {
            voiceController.stopListening()
        } else {
            _micTestState.value = MicTestUiState.Idle
            if (_assistantState.value is AssistantUiState.Error) {
                _assistantState.value = AssistantUiState.Idle
            }
            voiceController.startListening()
        }
    }

    fun runMicTest() {
        if (_micTestState.value is MicTestUiState.Testing) return
        voiceController.stopListening()
        voiceController.stopSpeaking()
        _micTestState.value = MicTestUiState.Testing(0f)

        viewModelScope.launch {
            val result = MicDiagnostics.runQuickTest(
                context = getApplication(),
                onLiveLevel = { level ->
                    if (_micTestState.value is MicTestUiState.Testing) {
                        _micTestState.value = MicTestUiState.Testing(level)
                    }
                }
            )
            // Once mic test succeeds, lock micVerifiedWorking = true so no false mic error shows again
            if (result.status == MicHealthStatus.WORKING || result.peakLevelPercent >= 6) {
                micVerifiedWorking = true
                voiceController.setMicVerifiedWorking(true)
                if (_assistantState.value is AssistantUiState.Error) {
                    _assistantState.value = AssistantUiState.Idle
                }
            }
            _micTestState.value = MicTestUiState.Completed(result)
            voiceController.speak(result.titleAr)
        }
    }

    fun dismissMicTest() {
        if (_micTestState.value !is MicTestUiState.Testing) {
            _micTestState.value = MicTestUiState.Idle
        }
    }

    fun dismissAssistantCard() {
        if (_assistantState.value !is AssistantUiState.Processing) {
            _assistantState.value = AssistantUiState.Idle
        }
    }

    fun speakText(text: String) {
        voiceController.speak(text, force = true)
    }

    private var isAiCallInFlight = false

    fun submitCommand(
        rawInput: String = _inputText.value,
        allowWhenProcessing: Boolean = false
    ) {
        val query = rawInput.trim()
        if (query.isEmpty()) return
        if (isAiCallInFlight) return
        if (!allowWhenProcessing && _assistantState.value is AssistantUiState.Processing) return

        _currentScreen.value = AppScreen.HOME
        _inputText.value = query
        voiceController.stopSpeaking()
        _assistantState.value = AssistantUiState.Processing
        isAiCallInFlight = true

        viewModelScope.launch {
            try {
                val activeTasks = repository.getActiveTasksOnce()
                val parsed = aiEngine.parseAndRespond(
                    userInput = query,
                    activeTasks = activeTasks
                )
                executeParsedCommand(query, parsed, activeTasks)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI command timed out", e)
                val msg = "انتهت مهلة الاتصال، تأكد من الإنترنت وجرب مرة تانية."
                _assistantState.value = AssistantUiState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process command", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "تعذر تنفيذ الطلب حالياً، حاول مرة أخرى."
                _assistantState.value = AssistantUiState.Error(detail)
            } finally {
                isAiCallInFlight = false
            }
        }
    }

    private suspend fun executeParsedCommand(
        userInput: String,
        command: ParsedNadeemCommand,
        activeTasks: List<TaskEntity>
    ) {
        var badge = command.actionType.labelAr

        when (command.actionType) {
            NadeemActionType.ADD_TASK -> {
                val title = command.title.ifBlank { userInput }
                repository.addTask(
                    title = title,
                    notes = command.notes,
                    isReminder = false,
                    isHighPriority = command.isHighPriority
                )
                badge = "تمت الإضافة للمهام"
            }

            NadeemActionType.ADD_REMINDER -> {
                val title = command.title.ifBlank { userInput }
                val timeLabel = formatTimeLabel(command.hour, command.minute)
                repository.addTask(
                    title = title,
                    notes = command.notes,
                    isReminder = true,
                    reminderTimeLabel = timeLabel,
                    reminderHour = command.hour,
                    reminderMinute = command.minute,
                    isHighPriority = true
                )
                val exec = ActionExecutor.executeExternal(
                    context = getApplication(),
                    command = command.copy(title = title),
                    onOpenGalleryPicker = { _events.tryEmit(OneTimeEvent.LaunchGalleryPicker) }
                )
                badge = if (command.hour != null) "تم ضبط التذكير $timeLabel" else exec.statusBadge
            }

            NadeemActionType.COMPLETE_TASK -> {
                val target = findMatchingTask(command, activeTasks)
                if (target != null) {
                    repository.setTaskCompleted(target.id, true)
                    badge = "تم إتمام: ${target.title}"
                } else {
                    badge = "تحقق من قائمة المهام"
                }
            }

            NadeemActionType.DELETE_TASK -> {
                val target = findMatchingTask(command, activeTasks)
                if (target != null) {
                    repository.deleteTask(target.id)
                    badge = "تم حذف: ${target.title}"
                } else {
                    badge = "تحقق من قائمة المهام"
                }
            }

            NadeemActionType.OPEN_GALLERY -> {
                _events.tryEmit(OneTimeEvent.LaunchGalleryPicker)
                badge = "تم فتح المعرض"
            }

            NadeemActionType.SET_ALARM -> {
                val label = command.title.ifBlank { "منبه نديم" }
                val timeLabel = formatTimeLabel(command.hour, command.minute)
                repository.addTask(
                    title = label,
                    isReminder = true,
                    reminderTimeLabel = timeLabel,
                    reminderHour = command.hour,
                    reminderMinute = command.minute,
                    isHighPriority = true
                )
                val exec = ActionExecutor.executeExternal(
                    context = getApplication(),
                    command = command.copy(title = label),
                    onOpenGalleryPicker = { _events.tryEmit(OneTimeEvent.LaunchGalleryPicker) }
                )
                badge = exec.statusBadge
            }

            else -> {
                val exec = ActionExecutor.executeExternal(
                    context = getApplication(),
                    command = command,
                    onOpenGalleryPicker = { _events.tryEmit(OneTimeEvent.LaunchGalleryPicker) }
                )
                badge = exec.statusBadge
            }
        }

        val targetParam = listOf(command.phoneNumber, command.query, command.title)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()

        repository.saveHistory(
            userInput = userInput,
            assistantReply = command.arabicReply,
            actionType = command.actionType.name,
            actionLabel = badge,
            generatedContent = command.generatedContent,
            targetParam = targetParam
        )

        // Keep executed text cleared cleanly only after execution succeeded
        _inputText.value = ""
        _assistantState.value = AssistantUiState.ActiveResult(
            userInput = userInput,
            command = command,
            statusBadge = badge
        )

        voiceController.speak(command.arabicReply)
    }

    fun reExecuteCommand(command: ParsedNadeemCommand) {
        val exec = ActionExecutor.executeExternal(
            context = getApplication(),
            command = command,
            onOpenGalleryPicker = { _events.tryEmit(OneTimeEvent.LaunchGalleryPicker) }
        )
        _events.tryEmit(OneTimeEvent.ShowToast(exec.statusBadge))
    }

    fun addManualTask(
        title: String,
        notes: String,
        isReminder: Boolean,
        hour: Int?,
        minute: Int?,
        isHighPriority: Boolean
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val timeLabel = if (isReminder) formatTimeLabel(hour, minute) else ""
            repository.addTask(
                title = title,
                notes = notes,
                isReminder = isReminder,
                reminderTimeLabel = timeLabel,
                reminderHour = hour,
                reminderMinute = minute,
                isHighPriority = isHighPriority
            )
            if (isReminder && hour != null) {
                ActionExecutor.executeExternal(
                    context = getApplication(),
                    command = ParsedNadeemCommand(
                        actionType = NadeemActionType.SET_ALARM,
                        arabicReply = "",
                        title = title,
                        hour = hour,
                        minute = minute ?: 0
                    ),
                    onOpenGalleryPicker = {}
                )
            }
            _events.tryEmit(OneTimeEvent.ShowToast("تمت إضافة المهمة"))
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            repository.setTaskCompleted(task.id, !task.isCompleted)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun copyText(text: String) {
        ActionExecutor.copyToClipboard(getApplication(), "Nadeem AI", text)
        _events.tryEmit(OneTimeEvent.ShowToast("تم النسخ للحافظة"))
    }

    fun shareText(text: String, targetPackage: String? = null) {
        ActionExecutor.shareText(getApplication(), text, targetPackage)
    }

    fun runQuickAction(actionType: NadeemActionType) {
        when (actionType) {
            NadeemActionType.OPEN_WHATSAPP -> submitCommand("افتح واتساب")
            NadeemActionType.OPEN_FACEBOOK -> submitCommand("افتح فيسبوك")
            NadeemActionType.OPEN_YOUTUBE -> submitCommand("افتح يوتيوب")
            NadeemActionType.OPEN_CAMERA -> submitCommand("افتح الكاميرا")
            NadeemActionType.OPEN_GALLERY -> submitCommand("افتح معرض الصور")
            NadeemActionType.OPEN_MAPS -> submitCommand("افتح الخرائط")
            NadeemActionType.SET_ALARM -> _inputText.value = "اضبط منبه الساعة "
            NadeemActionType.TRANSLATE -> _inputText.value = "ترجم للإنجليزي: "
            NadeemActionType.WRITE_POST -> _inputText.value = "اكتب بوست عن "
            else -> Unit
        }
    }

    private fun findMatchingTask(
        command: ParsedNadeemCommand,
        activeTasks: List<TaskEntity>
    ): TaskEntity? {
        if (command.targetTaskId != null) {
            activeTasks.firstOrNull { it.id == command.targetTaskId }?.let { return it }
        }
        val targetTitle = command.title.trim()
        if (targetTitle.isNotEmpty()) {
            return activeTasks.firstOrNull {
                it.title.contains(targetTitle, ignoreCase = true) ||
                    targetTitle.contains(it.title, ignoreCase = true)
            }
        }
        return null
    }

    private fun formatTimeLabel(hour: Int?, minute: Int?): String {
        if (hour == null) return ""
        val min = minute ?: 0
        val suffix = if (hour < 12) "ص" else "م"
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, suffix)
    }

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
