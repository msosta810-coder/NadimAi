package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.device.MicHealthStatus
import com.example.ui.MicTestUiState
import com.example.ui.theme.BorderPurple
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClarifyHeardCard(
    heardText: String,
    alternatives: List<String>,
    onConfirmExecute: (String) -> Unit,
    onEditText: (String) -> Unit,
    onRetryMic: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("clarify_heard_card"),
        shape = RoundedCornerShape(22.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.2.dp, ElectricPurple)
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
                        .background(WarningAmber.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "سمعت كذا، تقصد إيه؟",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarningAmber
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

            // Show the exact heard Arabic text prominently
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBackground.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, BorderPurple)
            ) {
                Text(
                    text = "“$heardText”",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            if (alternatives.isNotEmpty()) {
                Text(
                    text = "احتمالات تانية سمعتها:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    alternatives.forEach { alt ->
                        Surface(
                            onClick = { onConfirmExecute(alt) },
                            shape = RoundedCornerShape(50.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = alt,
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftLavender,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onConfirmExecute(heardText) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricPurple,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clarify_execute_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.clarify_execute),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                OutlinedButton(
                    onClick = { onEditText(heardText) },
                    border = BorderStroke(1.dp, BorderPurple),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("clarify_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = SoftLavender,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.clarify_edit),
                        color = SoftLavender,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                IconButton(
                    onClick = onRetryMic,
                    modifier = Modifier.testTag("clarify_retry_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.clarify_retry),
                        tint = LavenderGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SoundDetectedUnclearCard(
    peakPercent: Int,
    onRetryMic: () -> Unit,
    onTestMic: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sound_detected_unclear_card"),
        shape = RoundedCornerShape(20.dp),
        color = CardSurfaceElevated,
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (peakPercent > 0) "سمعت صوت ($peakPercent%) — تقصد إيه؟"
                        else "المايك ما استلمش كلام",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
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
                text = if (peakPercent > 0) {
                    "وصل صوت للمايك لكن الكلمات ما كانتش واضحة — اكتب طلبك بالأسفل مباشرة أو جرّب تقرب من المايك."
                } else {
                    "تقدر تكتب طلبك فوراً في مربع الكتابة الأساسي بالأسفل، أو تضغط \"جرب المايك\" للتأكد إنه شغال."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTestMic,
                    border = BorderStroke(1.dp, BorderPurple),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = SoftLavender,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.mic_test_button),
                        color = SoftLavender,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                OutlinedButton(
                    onClick = onRetryMic,
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.clarify_retry),
                        color = TextPrimary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MicDiagnosticCard(
    micTestState: MicTestUiState,
    onRetryTest: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (micTestState) {
        MicTestUiState.Idle -> Unit

        is MicTestUiState.Testing -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("mic_test_running_card"),
                shape = RoundedCornerShape(18.dp),
                color = CardSurfaceElevated,
                border = BorderStroke(1.dp, BorderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(SuccessEmerald)
                        )
                        Text(
                            text = "${stringResource(R.string.mic_testing)} (اتكلم دلوقتي)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { micTestState.liveLevel.coerceIn(0.05f, 1f) },
                        color = ElectricPurple,
                        trackColor = BorderSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50.dp))
                    )
                }
            }
        }

        is MicTestUiState.Completed -> {
            val res = micTestState.result
            val accent = when (res.status) {
                MicHealthStatus.WORKING -> SuccessEmerald
                MicHealthStatus.SILENT_OR_LOW -> WarningAmber
                MicHealthStatus.UNAVAILABLE -> ErrorRose
            }
            val icon = when (res.status) {
                MicHealthStatus.WORKING -> Icons.Rounded.CheckCircle
                MicHealthStatus.SILENT_OR_LOW -> Icons.Rounded.WarningAmber
                MicHealthStatus.UNAVAILABLE -> Icons.Rounded.ErrorOutline
            }

            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("mic_test_result_card"),
                shape = RoundedCornerShape(18.dp),
                color = accent.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = res.titleAr,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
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
                        text = res.detailAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onRetryTest,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.testTag("mic_test_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.mic_test_retry),
                                color = accent,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
