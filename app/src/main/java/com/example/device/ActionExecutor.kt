package com.example.device

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.util.Log
import com.example.domain.ExecutionResult
import com.example.domain.NadeemActionType
import com.example.domain.ParsedNadeemCommand
import java.util.Calendar

private const val TAG = "ActionExecutor"

object ActionExecutor {

    fun executeExternal(
        context: Context,
        command: ParsedNadeemCommand,
        onOpenGalleryPicker: () -> Unit
    ): ExecutionResult {
        return when (command.actionType) {
            NadeemActionType.OPEN_WHATSAPP -> openWhatsApp(context, command.phoneNumber, command.message)
            NadeemActionType.OPEN_FACEBOOK -> openFacebook(context)
            NadeemActionType.OPEN_YOUTUBE -> openYouTube(context, command.query)
            NadeemActionType.CALL -> dialNumber(context, command.phoneNumber)
            NadeemActionType.SEND_SMS -> sendSms(context, command.phoneNumber, command.message)
            NadeemActionType.OPEN_CAMERA -> openCamera(context)
            NadeemActionType.OPEN_GALLERY -> {
                onOpenGalleryPicker()
                ExecutionResult(success = true, statusBadge = "تم فتح المعرض", launchedExternal = true)
            }
            NadeemActionType.SET_ALARM -> setAlarm(
                context = context,
                hour = command.hour,
                minute = command.minute,
                label = command.title.ifBlank { "منبه نديم" }
            )
            NadeemActionType.ADD_REMINDER -> {
                if (command.hour != null) {
                    setAlarm(
                        context = context,
                        hour = command.hour,
                        minute = command.minute ?: 0,
                        label = command.title.ifBlank { "تذكير من نديم" }
                    )
                } else {
                    ExecutionResult(success = true, statusBadge = "تم حفظ التذكير")
                }
            }
            NadeemActionType.OPEN_MAPS -> openMaps(context, command.query)
            NadeemActionType.ADD_TASK -> ExecutionResult(true, "تمت الإضافة للمهام")
            NadeemActionType.COMPLETE_TASK -> ExecutionResult(true, "تم إتمام المهمة")
            NadeemActionType.DELETE_TASK -> ExecutionResult(true, "تم حذف المهمة")
            NadeemActionType.LIST_TASKS -> ExecutionResult(true, "مهامك الحالية")
            NadeemActionType.TRANSLATE -> ExecutionResult(true, "ترجمة جاهزة للنسخ")
            NadeemActionType.WRITE_POST -> ExecutionResult(true, "منشور جاهز للمشاركة")
            NadeemActionType.GENERAL_CHAT -> ExecutionResult(true, "تم التنفيذ")
        }
    }

    private fun openWhatsApp(context: Context, phone: String, message: String): ExecutionResult {
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
        val installedPkg = listOf("com.whatsapp", "com.whatsapp.w4b")
            .firstOrNull { isPackageInstalled(context, it) }

        return try {
            val intent = when {
                cleanPhone.isNotEmpty() -> {
                    val encodedMsg = Uri.encode(message)
                    val url = "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMsg"
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        if (installedPkg != null) setPackage(installedPkg)
                    }
                }
                message.isNotEmpty() && installedPkg != null -> {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                        setPackage(installedPkg)
                    }
                }
                installedPkg != null -> {
                    context.packageManager.getLaunchIntentForPackage(installedPkg)
                        ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://web.whatsapp.com"))
                }
                else -> {
                    val url = if (message.isNotEmpty()) {
                        "https://api.whatsapp.com/send?text=${Uri.encode(message)}"
                    } else {
                        "https://web.whatsapp.com"
                    }
                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                }
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(intent)
            ExecutionResult(true, "تم فتح واتساب", launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "openWhatsApp failed", e)
            openBrowserFallback(context, "https://api.whatsapp.com/send?text=${Uri.encode(message)}", "تم فتح واتساب")
        }
    }

    private fun openFacebook(context: Context): ExecutionResult {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage("com.facebook.katana")
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                context.startActivity(launch)
            } else {
                openBrowserFallback(context, "https://www.facebook.com", "تم فتح فيسبوك")
            }
            ExecutionResult(true, "تم فتح فيسبوك", launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "openFacebook failed", e)
            openBrowserFallback(context, "https://www.facebook.com", "تم فتح فيسبوك")
        }
    }

    private fun openYouTube(context: Context, query: String): ExecutionResult {
        return try {
            val isYouTubeInstalled = isPackageInstalled(context, "com.google.android.youtube")
            val intent = if (query.isNotBlank()) {
                val url = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    if (isYouTubeInstalled) setPackage("com.google.android.youtube")
                }
            } else if (isYouTubeInstalled) {
                context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            context.startActivity(intent)
            val badge = if (query.isNotBlank()) "تم البحث في يوتيوب" else "تم فتح يوتيوب"
            ExecutionResult(true, badge, launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "openYouTube failed", e)
            val url = if (query.isNotBlank()) {
                "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
            } else {
                "https://www.youtube.com"
            }
            openBrowserFallback(context, url, "تم فتح يوتيوب")
        }
    }

    private fun dialNumber(context: Context, phone: String): ExecutionResult {
        val cleanPhone = phone.replace(Regex("[^0-9+*#]"), "")
        return try {
            val uri = if (cleanPhone.isNotEmpty()) Uri.parse("tel:$cleanPhone") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ExecutionResult(true, "تم فتح الاتصال", launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "dialNumber failed", e)
            ExecutionResult(false, "تعذر فتح تطبيق الاتصال")
        }
    }

    private fun sendSms(context: Context, phone: String, message: String): ExecutionResult {
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanPhone")).apply {
                if (message.isNotBlank()) {
                    putExtra("sms_body", message)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutionResult(true, "تم فتح الرسائل", launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "sendSms failed", e)
            ExecutionResult(false, "تعذر فتح تطبيق الرسائل")
        }
    }

    private fun openCamera(context: Context): ExecutionResult {
        return try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                ExecutionResult(true, "تم فتح الكاميرا", launchedExternal = true)
            } else {
                val stillIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(stillIntent)
                ExecutionResult(true, "تم فتح الكاميرا", launchedExternal = true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "openCamera failed", e)
            ExecutionResult(false, "تعذر فتح الكاميرا على هذا الجهاز")
        }
    }

    fun openGalleryFallback(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "openGalleryFallback failed", e)
        }
    }

    private fun setAlarm(
        context: Context,
        hour: Int?,
        minute: Int?,
        label: String
    ): ExecutionResult {
        val cal = Calendar.getInstance()
        val targetHour = hour ?: ((cal.get(Calendar.HOUR_OF_DAY) + 1) % 24)
        val targetMinute = minute ?: cal.get(Calendar.MINUTE)
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, targetHour)
                putExtra(AlarmClock.EXTRA_MINUTES, targetMinute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val formatted = String.format("%02d:%02d", targetHour, targetMinute)
            ExecutionResult(true, "تم ضبط المنبه $formatted", launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "setAlarm failed", e)
            ExecutionResult(true, "تم تسجيل المنبه في التذكيرات")
        }
    }

    private fun openMaps(context: Context, query: String): ExecutionResult {
        val mapsInstalled = isPackageInstalled(context, "com.google.android.apps.maps")
        val encoded = Uri.encode(query)
        return try {
            val uri = if (query.isNotBlank()) {
                Uri.parse("geo:0,0?q=$encoded")
            } else {
                Uri.parse("geo:0,0")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                if (mapsInstalled) setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ExecutionResult(true, "تم فتح الخرائط", launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "openMaps failed", e)
            val url = if (query.isNotBlank()) "https://maps.google.com/?q=$encoded" else "https://maps.google.com"
            openBrowserFallback(context, url, "تم فتح الخرائط")
        }
    }

    private fun openBrowserFallback(context: Context, url: String, badge: String): ExecutionResult {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ExecutionResult(true, badge, launchedExternal = true)
        } catch (e: Exception) {
            Log.e(TAG, "Browser fallback failed for $url", e)
            ExecutionResult(false, "تعذر فتح التطبيق")
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, text: String, targetPackage: String? = null) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                if (!targetPackage.isNullOrBlank() && isPackageInstalled(context, targetPackage)) {
                    setPackage(targetPackage)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (targetPackage == null) {
                Intent.createChooser(intent, "مشاركة عبر").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                intent
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.e(TAG, "shareText failed", e)
        }
    }
}
