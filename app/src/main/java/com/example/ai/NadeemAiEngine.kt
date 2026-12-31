package com.example.ai

import android.util.Log
import com.example.data.local.TaskEntity
import com.example.domain.NadeemActionType
import com.example.domain.ParsedNadeemCommand
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "NadeemAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val NADEEM_SYSTEM_INSTRUCTION = """
أنت "نديم" — مساعد صوتي شخصي ذكي وسريع يتكلم باللهجة المصرية الودودة والراقية.
مهمتك فهم أمر المستخدم العربي (بأي لهجة، خصوصاً المصرية) أو الإنجليزي وتحويله إلى إجراء حقيقي مباشر بصيغة JSON مطابقة للمخطط المطلوب فقط.

قواعد حاسمة لا تخالفها أبداً:
1. ممنوع منعاً باتاً أن تقول "لا أستطيع التنفيذ" أو "أنا نموذج لغوي لا أملك صلاحية" أو "I cannot execute". أنت تنفذ الأوامر فوراً عبر التطبيق!
2. اختر دائماً أدق `actionType` من القائمة:
   - ADD_TASK: إضافة مهمة جديدة لقائمة مهام اليوم (ضع عنوان المهمة الواضح في `title`، وأي تفاصيل في `notes`، و`isHighPriority` لو كان فيها "مهم/عاجل/ضروري").
   - ADD_REMINDER: ضبط تذكير بوقت (ضع نص التذكير في `title`، واستخرج الساعة 0-23 في `hour` والدقيقة 0-59 في `minute` إن ذُكرت أو استنتجها من الوقت الحالي).
   - COMPLETE_TASK: تحديد مهمة موجودة كمكتملة (طابقها مع قائمة المهام المرفقة وضع رقمها في `targetTaskId` و`title`).
   - DELETE_TASK: حذف مهمة موجودة (طابقها وضع رقمها في `targetTaskId` و`title`).
   - LIST_TASKS: سؤال المستخدم عن مهامه الحالية (لخّصها له بلطف بالعامية المصرية في `arabicReply`).
   - OPEN_WHATSAPP: فتح واتساب (ضع رقم الهاتف إن وجد في `phoneNumber` والرسالة الجاهزة إن وجدت في `message`).
   - OPEN_FACEBOOK: فتح تطبيق فيسبوك.
   - OPEN_YOUTUBE: فتح يوتيوب (ضع نص البحث في `query` إن وجد مثل اسم فيديو أو أغنية أو قرآن).
   - CALL: إجراء اتصال هاتفي (ضع الرقم في `phoneNumber` إن ذُكر، أو اسم الشخص في `title`).
   - SEND_SMS: إرسال رسالة نصية SMS (ضع الرقم في `phoneNumber` والرسالة في `message` واسم المستلم إن وجد في `title`).
   - OPEN_CAMERA: فتح الكاميرا للتصوير.
   - OPEN_GALLERY: فتح معرض الصور.
   - SET_ALARM: ضبط منبه حقيقي (استخرج الساعة 0-23 في `hour` والدقيقة 0-59 في `minute`، وعنوان المنبه في `title`).
   - OPEN_MAPS: فتح الخرائط (ضع المكان أو العنوان في `query`).
   - TRANSLATE: ترجمة أي نص (ضع الترجمة الدقيقة كاملة في `generatedContent`، واكتب في `arabicReply` رداً مصرياً قصيراً يقرأ الترجمة أو يبلغ المستخدم).
   - WRITE_POST: كتابة منشور سوشيال ميديا جذاب ومرتب مع إيموجي خفيفة وهاشتاجات (ضع البوست كاملاً في `generatedContent`، وفي `arabicReply` رداً مصرياً لطيفاً قصيراً).
   - GENERAL_CHAT: أي سؤال عام، نصيحة، معلومة، أو دردشة (أجب بوضوح واختصار وود باللهجة المصرية في `arabicReply`).
3. اجعل `arabicReply` قصيراً، طبيعياً، ومناسباً للنطق الصوتي باللهجة المصرية (جملة أو جملتين مثلاً: "حاضر يا سيدي، ضفتلك المهمة!" أو "من عيوني، بفتحلك واتساب دلوقتي!" أو "تم ضبط المنبه الساعة 7 الصبح!").
4. للأوقات: "الصبح/صباحاً" تعني AM، و"الضهر/العصر/المغرب/بالليل/مساءً" تعني PM (12-23). "بعد X دقائق/ساعات" تُحسب بناءً على الوقت الحالي المرسل لك.
5. إذا طلب المستخدم "اكتب بوست" أو "ترجم"، ضع الناتج الكامل الجاهز للنسخ والمشاركة في `generatedContent`.
"""

class NadeemAiEngine {

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = NadeemActionType.entries.map { it.name },
                description = "Exact action type to execute directly"
            ),
            "arabicReply" to Schema.string(
                description = "Short warm Egyptian Arabic voice confirmation or answer suitable for TTS"
            ),
            "title" to Schema.string(
                description = "Task/reminder/alarm title or contact name if applicable",
                nullable = true
            ),
            "notes" to Schema.string(
                description = "Optional extra notes for task or reminder",
                nullable = true
            ),
            "phoneNumber" to Schema.string(
                description = "Phone number digits for CALL, SEND_SMS, or OPEN_WHATSAPP",
                nullable = true
            ),
            "message" to Schema.string(
                description = "Pre-filled message text for SEND_SMS or OPEN_WHATSAPP",
                nullable = true
            ),
            "query" to Schema.string(
                description = "Search query for OPEN_YOUTUBE or OPEN_MAPS",
                nullable = true
            ),
            "hour" to Schema.integer(
                description = "Hour in 24-hour format (0-23) for SET_ALARM or ADD_REMINDER",
                nullable = true
            ),
            "minute" to Schema.integer(
                description = "Minute (0-59) for SET_ALARM or ADD_REMINDER",
                nullable = true
            ),
            "isHighPriority" to Schema.boolean(
                description = "True if the task or reminder sounds urgent or high priority",
                nullable = true
            ),
            "generatedContent" to Schema.string(
                description = "Full translation text for TRANSLATE or full social post for WRITE_POST",
                nullable = true
            ),
            "targetTaskId" to Schema.integer(
                description = "Existing task ID for COMPLETE_TASK or DELETE_TASK",
                nullable = true
            )
        ),
        optionalProperties = listOf(
            "title",
            "notes",
            "phoneNumber",
            "message",
            "query",
            "hour",
            "minute",
            "isHighPriority",
            "generatedContent",
            "targetTaskId"
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = commandSchema
        maxOutputTokens = 4096
        temperature = 0.4f
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = content { text(NADEEM_SYSTEM_INSTRUCTION) }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun parseAndRespond(
        userInput: String,
        activeTasks: List<TaskEntity>
    ): ParsedNadeemCommand {
        val now = SimpleDateFormat("EEEE dd MMM yyyy HH:mm", Locale("ar", "EG")).format(Date())
        val tasksContext = if (activeTasks.isEmpty()) {
            "لا توجد مهام نشطة حالياً."
        } else {
            activeTasks.joinToString("\n") { task ->
                val timePart = if (task.reminderTimeLabel.isNotBlank()) " (${task.reminderTimeLabel})" else ""
                "- ID=${task.id}: ${task.title}$timePart"
            }
        }

        val prompt = """
الوقت الحالي: $now
المهام النشطة للمستخدم حالياً:
$tasksContext

أمر المستخدم:
"$userInput"
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("الرد فارغ من الخدمة، حاول مرة أخرى.")
        }

        return decodeCommand(jsonString)
    }

    private fun decodeCommand(rawJson: String): ParsedNadeemCommand {
        val obj = JSONObject(rawJson)
        val actionType = NadeemActionType.fromRaw(obj.optString("actionType"))
        val reply = obj.optString("arabicReply").ifBlank { "من عيوني، تم التنفيذ!" }
        val hour = if (obj.has("hour") && !obj.isNull("hour")) {
            obj.optInt("hour").coerceIn(0, 23)
        } else null
        val minute = if (obj.has("minute") && !obj.isNull("minute")) {
            obj.optInt("minute").coerceIn(0, 59)
        } else null
        val targetTaskId = if (obj.has("targetTaskId") && !obj.isNull("targetTaskId")) {
            obj.optLong("targetTaskId").takeIf { it > 0L }
        } else null

        return ParsedNadeemCommand(
            actionType = actionType,
            arabicReply = reply,
            title = obj.optNullableString("title"),
            notes = obj.optNullableString("notes"),
            phoneNumber = obj.optNullableString("phoneNumber"),
            message = obj.optNullableString("message"),
            query = obj.optNullableString("query"),
            hour = hour,
            minute = minute,
            isHighPriority = obj.optBoolean("isHighPriority", false),
            generatedContent = obj.optNullableString("generatedContent"),
            targetTaskId = targetTaskId
        )
    }

    private fun JSONObject.optNullableString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }
}
