package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.MagentaWave
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletDeep
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun PurpleSoundWave(
    isListening: Boolean,
    isProcessing: Boolean,
    isSpeaking: Boolean,
    soundLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sound_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isListening -> 1300
                    isProcessing -> 950
                    isSpeaking -> 1150
                    else -> 3400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val breathing by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_breathing"
    )

    val targetEnergy = when {
        isListening -> 0.55f + (soundLevel.coerceIn(0f, 1f) * 0.45f)
        isSpeaking -> 0.65f * breathing + 0.15f
        isProcessing -> 0.45f * breathing + 0.1f
        else -> 0.24f * breathing
    }

    val animatedEnergy by animateFloatAsState(
        targetValue = targetEnergy,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "wave_energy"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val maxAmp = (h * 0.42f) * animatedEnergy

        // Soft glowing horizontal aura behind the waves
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricPurple.copy(alpha = if (isListening || isSpeaking) 0.34f else 0.18f),
                    VioletDeep.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w / 2f, midY),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(w / 2f, midY)
        )

        val waveSpecs = listOf(
            WaveSpec(freq = 2.1f, ampFactor = 0.62f, speed = 1.0f, phaseOffset = 0.0f, strokeWidth = 2.2f, alpha = 0.42f, color = IndigoAccent),
            WaveSpec(freq = 3.0f, ampFactor = 0.82f, speed = -1.35f, phaseOffset = 1.4f, strokeWidth = 2.8f, alpha = 0.65f, color = MagentaWave),
            WaveSpec(freq = 2.5f, ampFactor = 1.0f, speed = 1.75f, phaseOffset = 2.6f, strokeWidth = 3.6f, alpha = 0.95f, color = SoftLavender)
        )

        val steps = 110
        waveSpecs.forEach { spec ->
            val path = Path()
            for (i in 0..steps) {
                val fraction = i / steps.toFloat()
                val x = fraction * w
                // Smooth Hann envelope so wave fades cleanly at both ends
                val envelope = sin(fraction * PI).toFloat()
                val taperedEnvelope = envelope * envelope
                val angle = (fraction * spec.freq * 2f * PI).toFloat() + (phase * spec.speed) + spec.phaseOffset
                val secondaryMod = 0.82f + 0.18f * sin(phase * 1.2f + fraction * 6f)
                val y = midY + sin(angle) * maxAmp * spec.ampFactor * taperedEnvelope * secondaryMod
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        spec.color.copy(alpha = 0f),
                        ElectricPurple.copy(alpha = spec.alpha),
                        spec.color.copy(alpha = spec.alpha),
                        LavenderGlow.copy(alpha = spec.alpha * 0.9f),
                        spec.color.copy(alpha = 0f)
                    )
                ),
                style = Stroke(width = spec.strokeWidth.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

private data class WaveSpec(
    val freq: Float,
    val ampFactor: Float,
    val speed: Float,
    val phaseOffset: Float,
    val strokeWidth: Float,
    val alpha: Float,
    val color: Color
)

@Composable
fun MicHeroButton(
    isListening: Boolean,
    isProcessing: Boolean,
    isSpeaking: Boolean,
    soundLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening) 1400 else 2800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "press_scale"
    )

    val voiceScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (soundLevel * 0.09f) else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "voice_scale"
    )

    val ringColor by animateColorAsState(
        targetValue = when {
            isListening -> MagentaWave
            isSpeaking -> LavenderGlow
            else -> ElectricPurple
        },
        label = "ring_color"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(136.dp)
    ) {
        // Outer ambient pulse ring
        Canvas(modifier = Modifier.size(136.dp)) {
            val baseRadius = size.minDimension * 0.34f
            val maxExtra = size.minDimension * 0.16f
            val activeAlpha = if (isListening || isSpeaking) 0.50f else 0.22f

            drawCircle(
                color = ringColor.copy(alpha = activeAlpha * (1f - pulseProgress)),
                radius = baseRadius + (maxExtra * pulseProgress),
                style = Stroke(width = 2.dp.toPx())
            )

            val secondProgress = (pulseProgress + 0.5f) % 1f
            drawCircle(
                color = ElectricPurple.copy(alpha = activeAlpha * 0.8f * (1f - secondProgress)),
                radius = baseRadius + (maxExtra * secondProgress),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Soft glowing radial bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (isListening) 0.40f else 0.24f),
                        Color.Transparent
                    )
                ),
                radius = size.minDimension * 0.48f
            )
        }

        // Tactile circular hero mic button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(pressScale * voiceScale)
                .size(84.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = if (isListening) {
                            listOf(MagentaWave, ElectricPurple, VioletDeep)
                        } else {
                            listOf(LavenderGlow, ElectricPurple, VioletDeep)
                        },
                        start = Offset(0f, 0f),
                        end = Offset(220f, 220f)
                    )
                )
                .border(
                    width = 1.5.dp,
                    color = SoftLavender.copy(alpha = if (isListening) 0.9f else 0.5f),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = SoftLavender),
                    enabled = !isProcessing,
                    onClick = onClick
                )
                .testTag("hero_mic_button")
        ) {
            when {
                isProcessing -> CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = TextPrimary,
                    strokeWidth = 3.dp
                )
                isListening -> Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = stringResource(R.string.mic_stop),
                    tint = TextPrimary,
                    modifier = Modifier.size(36.dp)
                )
                isSpeaking -> Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.status_speaking),
                    tint = TextPrimary,
                    modifier = Modifier.size(36.dp)
                )
                else -> Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.mic_start),
                    tint = TextPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}
