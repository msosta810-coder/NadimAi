package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.device.ActionExecutor
import com.example.ui.AppScreen
import com.example.ui.NadeemViewModel
import com.example.ui.OneTimeEvent
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.NadeemTheme

private enum class PendingMicAction {
    NONE,
    START_LISTENING,
    RUN_MIC_TEST
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Dark obsidian edge-to-edge system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            NadeemTheme {
                val context = LocalContext.current
                val vm: NadeemViewModel = viewModel()

                val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
                val tasks by vm.tasks.collectAsStateWithLifecycle()
                val history by vm.history.collectAsStateWithLifecycle()
                val assistantState by vm.assistantState.collectAsStateWithLifecycle()
                val micTestState by vm.micTestState.collectAsStateWithLifecycle()
                val isListening by vm.isListening.collectAsStateWithLifecycle()
                val isContinuousActive by vm.isContinuousActive.collectAsStateWithLifecycle()
                val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()
                val partialText by vm.partialText.collectAsStateWithLifecycle()
                val soundLevel by vm.soundLevel.collectAsStateWithLifecycle()
                val remainingSeconds by vm.remainingSeconds.collectAsStateWithLifecycle()
                val activeLocale by vm.activeLocale.collectAsStateWithLifecycle()
                val voiceReplyEnabled by vm.voiceReplyEnabled.collectAsStateWithLifecycle()
                val inputText by vm.inputText.collectAsStateWithLifecycle()

                var pendingMicAction by remember { mutableStateOf(PendingMicAction.NONE) }

                // Runtime RECORD_AUDIO permission flow (routes back to either listening or mic test)
                val micPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val next = pendingMicAction
                    pendingMicAction = PendingMicAction.NONE
                    if (granted) {
                        when (next) {
                            PendingMicAction.START_LISTENING -> vm.toggleListening()
                            PendingMicAction.RUN_MIC_TEST -> vm.runMicTest()
                            PendingMicAction.NONE -> Unit
                        }
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.mic_permission_needed),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // Zero-permission Android Photo Picker for "افتح المعرض"
                val galleryLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        Toast.makeText(context, "تم اختيار الصورة بنجاح", Toast.LENGTH_SHORT).show()
                    }
                }

                val onMicClick: () -> Unit = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        vm.toggleListening()
                    } else {
                        pendingMicAction = PendingMicAction.START_LISTENING
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }

                val onTestMicClick: () -> Unit = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        vm.runMicTest()
                    } else {
                        pendingMicAction = PendingMicAction.RUN_MIC_TEST
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }

                LaunchedEffect(vm) {
                    vm.events.collect { event ->
                        when (event) {
                            is OneTimeEvent.LaunchGalleryPicker -> {
                                runCatching {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                        )
                                    )
                                }.onFailure {
                                    ActionExecutor.openGalleryFallback(context)
                                }
                            }

                            is OneTimeEvent.ShowToast -> {
                                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        AppScreen.HOME -> HomeScreen(
                            tasks = tasks,
                            assistantState = assistantState,
                            micTestState = micTestState,
                            isListening = isListening,
                            isContinuousActive = isContinuousActive,
                            isSpeaking = isSpeaking,
                            partialText = partialText,
                            soundLevel = soundLevel,
                            remainingSeconds = remainingSeconds,
                            activeLocale = activeLocale,
                            voiceReplyEnabled = voiceReplyEnabled,
                            inputText = inputText,
                            onInputChange = vm::updateInputText,
                            onSubmitCommand = vm::submitCommand,
                            onMicClick = onMicClick,
                            onTestMicClick = onTestMicClick,
                            onDismissMicTest = vm::dismissMicTest,
                            onToggleVoiceReply = vm::toggleVoiceReply,
                            onOpenTasks = { vm.navigateTo(AppScreen.TASKS) },
                            onOpenHistory = { vm.navigateTo(AppScreen.HISTORY) },
                            onQuickAction = vm::runQuickAction,
                            onToggleTask = vm::toggleTaskCompleted,
                            onDeleteTask = vm::deleteTask,
                            onAddManualTask = vm::addManualTask,
                            onCopyText = vm::copyText,
                            onShareText = vm::shareText,
                            onSpeakText = vm::speakText,
                            onReExecute = vm::reExecuteCommand,
                            onDismissCard = vm::dismissAssistantCard
                        )

                        AppScreen.TASKS -> TasksScreen(
                            tasks = tasks,
                            onBack = { vm.navigateTo(AppScreen.HOME) },
                            onToggleTask = vm::toggleTaskCompleted,
                            onDeleteTask = vm::deleteTask,
                            onAddManualTask = vm::addManualTask
                        )

                        AppScreen.HISTORY -> HistoryScreen(
                            history = history,
                            onBack = { vm.navigateTo(AppScreen.HOME) },
                            onRunExample = { phrase -> vm.submitCommand(phrase) },
                            onCopyText = vm::copyText,
                            onShareText = vm::shareText,
                            onSpeakText = vm::speakText,
                            onDeleteItem = vm::deleteHistoryItem,
                            onClearAll = vm::clearHistory
                        )
                    }
                }
            }
        }
    }
}
