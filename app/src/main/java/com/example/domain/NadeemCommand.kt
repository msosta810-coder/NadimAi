package com.example.domain

enum class NadeemActionType(val labelAr: String) {
    ADD_TASK("إضافة مهمة"),
    ADD_REMINDER("ضبط تذكير"),
    COMPLETE_TASK("إتمام مهمة"),
    DELETE_TASK("حذف مهمة"),
    LIST_TASKS("عرض المهام"),
    OPEN_WHATSAPP("فتح واتساب"),
    OPEN_FACEBOOK("فتح فيسبوك"),
    OPEN_YOUTUBE("فتح يوتيوب"),
    CALL("اتصال هاتفي"),
    SEND_SMS("إرسال رسالة"),
    OPEN_CAMERA("فتح الكاميرا"),
    OPEN_GALLERY("فتح المعرض"),
    SET_ALARM("ضبط منبه"),
    OPEN_MAPS("فتح الخرائط"),
    TRANSLATE("ترجمة فورية"),
    WRITE_POST("كتابة منشور"),
    GENERAL_CHAT("رد ذكي");

    companion object {
        fun fromRaw(raw: String?): NadeemActionType {
            if (raw.isNullOrBlank()) return GENERAL_CHAT
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: GENERAL_CHAT
        }
    }
}

data class ParsedNadeemCommand(
    val actionType: NadeemActionType,
    val arabicReply: String,
    val title: String = "",
    val notes: String = "",
    val phoneNumber: String = "",
    val message: String = "",
    val query: String = "",
    val hour: Int? = null,
    val minute: Int? = null,
    val isHighPriority: Boolean = false,
    val generatedContent: String = "",
    val targetTaskId: Long? = null
)

data class ExecutionResult(
    val success: Boolean,
    val statusBadge: String,
    val launchedExternal: Boolean = false
)

data class ExampleCommand(
    val category: String,
    val phrase: String,
    val actionType: NadeemActionType
)

val DefaultExampleCommands = listOf(
    ExampleCommand("المهام", "أضف مهمة شراء لبن وعيش النهاردة", NadeemActionType.ADD_TASK),
    ExampleCommand("تذكير", "فكرني بموعد الدكتور الساعة 6 المغرب", NadeemActionType.ADD_REMINDER),
    ExampleCommand("منبه", "اضبط منبه الساعة 7 الصبح للشغل", NadeemActionType.SET_ALARM),
    ExampleCommand("واتساب", "افتح واتساب وابعت رسالة صباح الخير", NadeemActionType.OPEN_WHATSAPP),
    ExampleCommand("فيسبوك", "افتح فيسبوك", NadeemActionType.OPEN_FACEBOOK),
    ExampleCommand("يوتيوب", "افتح يوتيوب وشغل قرآن هادي", NadeemActionType.OPEN_YOUTUBE),
    ExampleCommand("اتصال", "اتصل برقم 01001234567", NadeemActionType.CALL),
    ExampleCommand("رسالة", "ابعت رسالة SMS لرقم 01001234567 أنا في الطريق", NadeemActionType.SEND_SMS),
    ExampleCommand("الكاميرا", "افتح الكاميرا", NadeemActionType.OPEN_CAMERA),
    ExampleCommand("المعرض", "افتح معرض الصور", NadeemActionType.OPEN_GALLERY),
    ExampleCommand("الخرائط", "افتح الخرائط وابحث عن أقرب صيدلية", NadeemActionType.OPEN_MAPS),
    ExampleCommand("ترجمة", "ترجم للإنجليزي: أتمنى لك يوماً سعيداً وموفقاً", NadeemActionType.TRANSLATE),
    ExampleCommand("كتابة بوست", "اكتب بوست حلو عن بداية يوم جديد مع قهوة الصباح", NadeemActionType.WRITE_POST)
)
