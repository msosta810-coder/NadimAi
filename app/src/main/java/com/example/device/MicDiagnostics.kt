package com.example.device

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

private const val TAG = "MicDiagnostics"
private const val SAMPLE_RATE = 16000
private const val TEST_DURATION_MS = 2000L

enum class MicHealthStatus {
    WORKING,
    SILENT_OR_LOW,
    UNAVAILABLE
}

data class MicDiagnosticResult(
    val status: MicHealthStatus,
    val titleAr: String,
    val detailAr: String,
    val peakLevelPercent: Int,
    val speechServiceAvailable: Boolean
)

object MicDiagnostics {

    @SuppressLint("MissingPermission")
    suspend fun runQuickTest(
        context: Context,
        onLiveLevel: (Float) -> Unit
    ): MicDiagnosticResult = withContext(Dispatchers.IO) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val speechAvailable = SpeechRecognizer.isRecognitionAvailable(context)

        if (!hasPermission) {
            return@withContext MicDiagnosticResult(
                status = MicHealthStatus.UNAVAILABLE,
                titleAr = "المايك محتاج إذن",
                detailAr = "اسمح بصلاحية الميكروفون أو استخدم مربع الكتابة الأساسي بالأسفل.",
                peakLevelPercent = 0,
                speechServiceAvailable = speechAvailable
            )
        }

        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            return@withContext MicDiagnosticResult(
                status = MicHealthStatus.UNAVAILABLE,
                titleAr = "المايك مش شغال",
                detailAr = "الجهاز لم يوفر قناة تسجيل صوت صالحة — استخدم الكتابة بالأسفل.",
                peakLevelPercent = 0,
                speechServiceAvailable = speechAvailable
            )
        }

        val bufferSize = maxOf(minBuffer, SAMPLE_RATE / 5)
        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                return@withContext MicDiagnosticResult(
                    status = MicHealthStatus.UNAVAILABLE,
                    titleAr = "تعذر تشغيل المايك",
                    detailAr = "المايك غير متاح أو مستخدم بتطبيق تاني — استخدم مربع الكتابة.",
                    peakLevelPercent = 0,
                    speechServiceAvailable = speechAvailable
                )
            }

            recorder.startRecording()
            val samples = ShortArray(bufferSize / 2)
            var peakSample = 0
            var maxRms = 0.0
            var totalReads = 0
            val startTime = System.currentTimeMillis()

            while (System.currentTimeMillis() - startTime < TEST_DURATION_MS) {
                val read = recorder.read(samples, 0, samples.size)
                if (read > 0) {
                    totalReads++
                    var sumSq = 0.0
                    var localPeak = 0
                    for (i in 0 until read) {
                        val s = abs(samples[i].toInt())
                        if (s > localPeak) localPeak = s
                        sumSq += s.toDouble() * s.toDouble()
                    }
                    if (localPeak > peakSample) peakSample = localPeak
                    val rms = sqrt(sumSq / read.toDouble())
                    if (rms > maxRms) maxRms = rms
                    val normalized = (rms / 6500.0).toFloat().coerceIn(0f, 1f)
                    onLiveLevel(normalized)
                }
            }

            val peakPercent = ((maxRms / 6000.0) * 100.0).toInt()
                .coerceAtLeast(((peakSample / 28000.0) * 100.0).toInt())
                .coerceIn(0, 100)

            val speechNote = if (speechAvailable) {
                "التعرف الصوتي مضبوط على العربية المصرية (ar-EG)."
            } else {
                "تنبيه: خدمة Google للتعرف على الكلام غير متوفرة، لكن الكتابة شغالة ممتاز."
            }

            return@withContext when {
                totalReads == 0 -> MicDiagnosticResult(
                    status = MicHealthStatus.UNAVAILABLE,
                    titleAr = "المايك مش بيسجل",
                    detailAr = "لم تصل أي إشارة من المايك. استخدم مربع الكتابة الأساسي.",
                    peakLevelPercent = 0,
                    speechServiceAvailable = speechAvailable
                )

                peakPercent >= 6 && speechAvailable -> MicDiagnosticResult(
                    status = MicHealthStatus.WORKING,
                    titleAr = "المايك شغال تمام!",
                    detailAr = "قوة الصوت الملتقطة: $peakPercent% — $speechNote",
                    peakLevelPercent = peakPercent,
                    speechServiceAvailable = true
                )

                peakPercent >= 6 && !speechAvailable -> MicDiagnosticResult(
                    status = MicHealthStatus.SILENT_OR_LOW,
                    titleAr = "المايك شغال، لكن تحويل الصوت لنص غير متاح",
                    detailAr = "قوة الصوت: $peakPercent% — $speechNote",
                    peakLevelPercent = peakPercent,
                    speechServiceAvailable = false
                )

                else -> MicDiagnosticResult(
                    status = MicHealthStatus.SILENT_OR_LOW,
                    titleAr = "المايك مفتوح لكن الصوت ضعيف جداً",
                    detailAr = "قوة الصوت: $peakPercent% — اتكلم أقرب للمايك أو اتأكد إنه مش مكتوم (أو اكتب طلبك بالأسفل).",
                    peakLevelPercent = peakPercent,
                    speechServiceAvailable = speechAvailable
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Mic diagnostic failed", e)
            return@withContext MicDiagnosticResult(
                status = MicHealthStatus.UNAVAILABLE,
                titleAr = "المايك مش شغال هنا",
                detailAr = "حدث خطأ أثناء الاختبار — تقدر تستخدم الكتابة بشكل أساسي وبدون أي مشاكل.",
                peakLevelPercent = 0,
                speechServiceAvailable = speechAvailable
            )
        } finally {
            runCatching {
                if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            }
            runCatching { recorder?.release() }
            onLiveLevel(0f)
        }
    }
}
