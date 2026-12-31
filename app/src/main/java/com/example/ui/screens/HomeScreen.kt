package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TaskEntity
import com.example.domain.NadeemActionType
import com.example.domain.ParsedNadeemCommand
import com.example.ui.AssistantUiState
import com.example.ui.MicTestUiState
import com.example.ui.components.AddTaskDialog
import com.example.ui.components.MicDiagnosticCard
import com.example.ui.components.PurpleSoundWave
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.BorderPurple
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.InputSurface
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.MagentaWave
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDeep

private data class QuickChipItem(
    val labelRes: Int,
    val icon: ImageVector,
    val actionType: NadeemActionType
)

private val QuickActionChips = listOf(
    QuickChipItem(R.string.chip_whatsapp, Icons.Rounded.Chat, NadeemActionType.OPEN_WHATSAPP),
    QuickChipItem(R.string.chip_alarm, Icons.Rounded.Alarm, NadeemActionType.SET_ALARM),
    QuickChipItem(R.string.chip_translate, Icons.Rounded.Translate, NadeemActionType.TRANSLATE),
    QuickChipItem(R.string.chip_post, Icons.Rounded.EditNote, NadeemActionType.WRITE_POST),
    QuickChipItem(R.string.chip_camera, Icons.Rounded.CameraAlt, NadeemActionType.OPEN_CAMERA),
    QuickChipItem(R.string.chip_gallery, Icons.Rounded.PhotoLibrary, NadeemActionType.OPEN_GALLERY),
    QuickChipItem(R.string.chip_youtube, Icons.Rounded.PlayCircleOutline, NadeemActionType.OPEN_YOUTUBE),
    QuickChipItem(R.string.chip_maps, Icons.Rounded.Map, NadeemActionType.OPEN_MAPS),
    QuickChipItem(R.string.chip_facebook, Icons.Rounded.Public, NadeemActionType.OPEN_FACEBOOK)
)

@Composable
fun HomeScreen(
    tasks: List<TaskEntity>,
    assistantState: AssistantUiState,
    micTestState: MicTestUiState,
    isListening: Boolean,
    isContinuousActive: Boolean,
    isSpeaking: Boolean,
    partialText: String,
    soundLevel: Float,
    remainingSeconds: Int,
    activeLocale: String,
    voiceReplyEnabled: Boolean,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSubmitCommand: (String) -> Unit,
    onMicClick: () -> Unit,
    onTestMicClick: () -> Unit,
    onDismissMicTest: () -> Unit,
    onToggleVoiceReply: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenHistory: () -> Unit,
    onQuickAction: (NadeemActionType) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAddManualTask: (String, String, Boolean, Int?, Int?, Boolean) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String, String?) -> Unit,
    onSpeakText: (String) -> Unit,
    onReExecute: (ParsedNadeemCommand) -> Unit,
    onDismissCard: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }
    val activeTaskCount = remember(tasks) { tasks.count { !it.isCompleted } }
    val previewTasks = remember(tasks) { tasks.take(5) }
    val isProcessing = assistantState is AssistantUiState.Processing
    val isMicActive = isListening || isContinuousActive

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        // Ambient radial purple aura behind Voice Assistant Mode
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricPurple.copy(alpha = if (isMicActive) 0.28f else 0.14f),
                            VioletDeep.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(540f, 300f),
                        radius = 740f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            NadeemTopBar(
                activeTaskCount = activeTaskCount,
                voiceReplyEnabled = voiceReplyEnabled,
                onToggleVoiceReply = onToggleVoiceReply,
                onOpenHistory = onOpenHistory,
                onOpenTasks = onOpenTasks
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Voice Assistant Mode + Primary Typing Entry + Optional Mic Controls
                item(key = "voice_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .padding(top = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Locale & status badge showing ar-EG explicitly
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = CardSurfaceElevated.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, BorderPurple)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isMicActive -> SuccessEmerald
                                                isProcessing -> LavenderGlow
                                                isSpeaking -> ElectricPurple
                                                else -> SoftLavender
                                            }
                                        )
                                )
                                Text(
                                    text = if (isMicActive) "استماع متواصل • $remainingSeconds ث • $activeLocale"
                                    else "العربية المصرية • $activeLocale",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SoftLavender
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val statusText = when {
                            isMicActive -> stringResource(R.string.status_listening)
                            isProcessing -> stringResource(R.string.status_processing)
                            isSpeaking -> stringResource(R.string.status_speaking)
                            else -> stringResource(R.string.status_listening)
                        }

                        val hintText = when {
                            isMicActive && partialText.isNotBlank() -> "سمعت: “$partialText”"
                            isMicActive -> stringResource(R.string.status_continuous_listening)
                            isProcessing -> "بنفذ…"
                            isSpeaking -> "تقدر تكتب أمر جديد أو توقف الصوت"
                            else -> stringResource(R.string.status_idle_hint)
                        }

                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("assistant_status_title")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isMicActive && partialText.isNotBlank()) SuccessEmerald else TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Purple live sound wave
                        PurpleSoundWave(
                            isListening = isMicActive,
                            isProcessing = isProcessing,
                            isSpeaking = isSpeaking,
                            soundLevel = soundLevel,
                            modifier = Modifier.height(74.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Optional Voice Controls Row: secondary Mic button + "جرب المايك" test button
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onMicClick,
                                enabled = !isProcessing,
                                border = BorderStroke(
                                    width = if (isMicActive) 1.5.dp else 1.dp,
                                    color = if (isMicActive) MagentaWave else BorderPurple
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isMicActive) ElectricPurple.copy(alpha = 0.24f) else CardSurface,
                                    contentColor = if (isMicActive) TextPrimary else SoftLavender
                                ),
                                shape = RoundedCornerShape(50.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("hero_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (isMicActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = stringResource(
                                        if (isMicActive) R.string.mic_stop else R.string.mic_start
                                    ),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isMicActive) stringResource(R.string.mic_stop)
                                    else stringResource(R.string.mic_optional_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = onTestMicClick,
                                enabled = micTestState !is MicTestUiState.Testing,
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CardSurface,
                                    contentColor = LavenderGlow
                                ),
                                shape = RoundedCornerShape(50.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("test_mic_button")
                            ) {
                                if (micTestState is MicTestUiState.Testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        color = LavenderGlow,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.mic_test_button),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Mic diagnostic live / result card
                item(key = "mic_diagnostic") {
                    AnimatedVisibility(
                        visible = micTestState !is MicTestUiState.Idle,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        MicDiagnosticCard(
                            micTestState = micTestState,
                            onRetryTest = onTestMicClick,
                            onDismiss = onDismissMicTest,
                            modifier = Modifier.widthIn(max = 580.dp)
                        )
                    }
                }

                // Assistant Response / Error Card
                item(key = "assistant_reply") {
                    AnimatedVisibility(
                        visible = assistantState is AssistantUiState.ActiveResult ||
                            assistantState is AssistantUiState.Error,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        when (assistantState) {
                            is AssistantUiState.ActiveResult -> AssistantReplyCard(
                                state = assistantState,
                                onCopy = onCopyText,
                                onShare = onShareText,
                                onSpeak = onSpeakText,
                                onReExecute = onReExecute,
                                onDismiss = onDismissCard,
                                modifier = Modifier.widthIn(max = 580.dp)
                            )

                            is AssistantUiState.Error -> AssistantErrorCard(
                                message = assistantState.message,
                                onDismiss = onDismissCard,
                                modifier = Modifier.widthIn(max = 580.dp)
                            )

                            else -> Unit
                        }
                    }
                }

                // Quick Commands horizontal strip
                item(key = "quick_chips") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.quick_commands),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(QuickActionChips, key = { it.actionType.name }) { chip ->
                                Surface(
                                    onClick = { onQuickAction(chip.actionType) },
                                    shape = RoundedCornerShape(50.dp),
                                    color = CardSurface,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier.testTag("quick_chip_${chip.actionType.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = chip.icon,
                                            contentDescription = null,
                                            tint = LavenderGlow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(chip.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // "مهامي اليوم" header
                item(key = "tasks_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.my_tasks_today),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            if (activeTaskCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(ElectricPurple.copy(alpha = 0.2f))
                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "$activeTaskCount",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SoftLavender,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (tasks.isNotEmpty()) {
                                TextButton(
                                    onClick = onOpenTasks,
                                    modifier = Modifier.testTag("view_all_tasks_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.view_all),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LavenderGlow
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.testTag("home_add_task_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.add_task),
                                    tint = ElectricPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                if (previewTasks.isEmpty()) {
                    item(key = "tasks_empty") {
                        EmptyTasksHomeCard(
                            onAddSample = { phrase -> onSubmitCommand(phrase) },
                            modifier = Modifier.widthIn(max = 580.dp)
                        )
                    }
                } else {
                    items(previewTasks, key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            onToggleCompleted = { onToggleTask(task) },
                            onDelete = { onDeleteTask(task) },
                            modifier = Modifier.widthIn(max = 580.dp)
                        )
                    }
                }
            }

            // PRIMARY typing input card anchored cleanly at the bottom
            PrimaryTypingCommandBar(
                value = inputText,
                isProcessing = isProcessing,
                isMicActive = isMicActive,
                focusRequester = inputFocusRequester,
                onValueChange = onInputChange,
                onSend = { onSubmitCommand(inputText) },
                onMicClick = onMicClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, notes, isReminder, hour, minute, isHighPriority ->
                onAddManualTask(title, notes, isReminder, hour, minute, isHighPriority)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun NadeemTopBar(
    activeTaskCount: Int,
    voiceReplyEnabled: Boolean,
    onToggleVoiceReply: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTasks: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.nadeem_icon_fg_1798663889085),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.dp, BorderPurple, CircleShape)
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleVoiceReply,
                modifier = Modifier.testTag("toggle_voice_reply_button")
            ) {
                Icon(
                    imageVector = if (voiceReplyEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                    else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = stringResource(
                        if (voiceReplyEnabled) R.string.voice_on else R.string.voice_off
                    ),
                    tint = if (voiceReplyEnabled) LavenderGlow else TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier.testTag("open_history_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = stringResource(R.string.open_history),
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenTasks,
                modifier = Modifier.testTag("open_tasks_button")
            ) {
                BadgedBox(
                    badge = {
                        if (activeTaskCount > 0) {
                            Badge(
                                containerColor = ElectricPurple,
                                contentColor = TextPrimary
                            ) {
                                Text("$activeTaskCount")
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = stringResource(R.string.open_tasks),
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantReplyCard(
    state: AssistantUiState.ActiveResult,
    onCopy: (String) -> Unit,
    onShare: (String, String?) -> Unit,
    onSpeak: (String) -> Unit,
    onReExecute: (ParsedNadeemCommand) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cmd = state.command
    val hasGenerated = cmd.generatedContent.isNotBlank()
    val canReLaunch = cmd.actionType in setOf(
        NadeemActionType.OPEN_WHATSAPP,
        NadeemActionType.OPEN_FACEBOOK,
        NadeemActionType.OPEN_YOUTUBE,
        NadeemActionType.CALL,
        NadeemActionType.SEND_SMS,
        NadeemActionType.OPEN_CAMERA,
        NadeemActionType.OPEN_GALLERY,
        NadeemActionType.SET_ALARM,
        NadeemActionType.OPEN_MAPS
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("assistant_reply_card"),
        shape = RoundedCornerShape(22.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.dp, BorderPurple)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(ElectricPurple.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = actionIcon(cmd.actionType),
                        contentDescription = null,
                        tint = SoftLavender,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = state.statusBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftLavender
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.dismiss),
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = cmd.arabicReply,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )

            if (hasGenerated) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianBackground.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text(
                        text = cmd.generatedContent,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftLavender,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val shareTarget = if (hasGenerated) cmd.generatedContent else cmd.arabicReply

                Surface(
                    onClick = { onSpeak(shareTarget) },
                    shape = RoundedCornerShape(50.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = LavenderGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.speak_again),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }

                if (hasGenerated) {
                    IconButton(onClick = { onCopy(cmd.generatedContent) }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.copy),
                            tint = SoftLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { onShare(cmd.generatedContent, null) }) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.share),
                            tint = SoftLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (canReLaunch) {
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        onClick = { onReExecute(cmd) },
                        shape = RoundedCornerShape(50.dp),
                        color = ElectricPurple
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.execute_now),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantErrorCard(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ErrorRose.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.dismiss),
                    tint = ErrorRose,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyTasksHomeCard(
    onAddSample: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ElectricPurple.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TaskAlt,
                    contentDescription = null,
                    tint = LavenderGlow,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(R.string.empty_tasks_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.empty_tasks_hint),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "أضف مهمة قراءة 10 صفحات",
                    "فكرني أشرب مياه الساعة 4"
                ).forEach { suggestion ->
                    Surface(
                        onClick = { onAddSample(suggestion) },
                        shape = RoundedCornerShape(50.dp),
                        color = CardSurfaceElevated,
                        border = BorderStroke(1.dp, BorderPurple)
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftLavender,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryTypingCommandBar(
    value: String,
    isProcessing: Boolean,
    isMicActive: Boolean,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = InputSurface,
        border = BorderStroke(
            width = if (value.isNotBlank()) 1.8.dp else 1.2.dp,
            color = if (value.isNotBlank()) ElectricPurple else BorderPurple
        ),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Primary prominent text field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    maxLines = 3,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(ElectricPurple),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (value.isNotBlank() && !isProcessing) onSend() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .padding(vertical = 8.dp)
                        .testTag("ask_nadeem_input")
                )
            }

            // Action row: PRIMARY bright purple Send button + subtle optional Mic icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Optional compact Mic icon button
                IconButton(
                    onClick = onMicClick,
                    enabled = !isProcessing,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isMicActive) ElectricPurple.copy(alpha = 0.25f) else CardSurfaceElevated
                        )
                        .testTag("input_mic_button")
                ) {
                    Icon(
                        imageVector = if (isMicActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(
                            if (isMicActive) R.string.mic_stop else R.string.mic_optional_label
                        ),
                        tint = if (isMicActive) MagentaWave else LavenderGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // PRIMARY bright purple Send CTA button
                Button(
                    onClick = onSend,
                    enabled = value.isNotBlank() && !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricPurple,
                        contentColor = TextPrimary,
                        disabledContainerColor = VioletDeep.copy(alpha = 0.45f),
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(50.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("send_command_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = TextPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.send_command),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}

fun actionIcon(type: NadeemActionType): ImageVector = when (type) {
    NadeemActionType.ADD_TASK, NadeemActionType.LIST_TASKS -> Icons.Rounded.Checklist
    NadeemActionType.COMPLETE_TASK -> Icons.Rounded.TaskAlt
    NadeemActionType.DELETE_TASK -> Icons.Rounded.Close
    NadeemActionType.ADD_REMINDER, NadeemActionType.SET_ALARM -> Icons.Rounded.Alarm
    NadeemActionType.OPEN_WHATSAPP -> Icons.Rounded.Chat
    NadeemActionType.OPEN_FACEBOOK -> Icons.Rounded.Public
    NadeemActionType.OPEN_YOUTUBE -> Icons.Rounded.PlayCircleOutline
    NadeemActionType.CALL -> Icons.Rounded.Call
    NadeemActionType.SEND_SMS -> Icons.Rounded.Sms
    NadeemActionType.OPEN_CAMERA -> Icons.Rounded.CameraAlt
    NadeemActionType.OPEN_GALLERY -> Icons.Rounded.PhotoLibrary
    NadeemActionType.OPEN_MAPS -> Icons.Rounded.Map
    NadeemActionType.TRANSLATE -> Icons.Rounded.Translate
    NadeemActionType.WRITE_POST -> Icons.Rounded.EditNote
    NadeemActionType.GENERAL_CHAT -> Icons.Rounded.AutoAwesome
}
