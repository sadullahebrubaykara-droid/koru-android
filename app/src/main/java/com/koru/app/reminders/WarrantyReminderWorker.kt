package com.koru.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.ExistingWorkPolicy
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class WarrantyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: "Belge"
        val days = inputData.getInt(KEY_DAYS, 0)
        val channelId = "koru_warranty_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Garanti hatırlatmaları", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Garanti bitiş tarihleri için KORU hatırlatmaları"
                }
            )
        }

        val message = when (days) {
            7 -> "Garanti süresinin bitmesine 7 gün kaldı."
            1 -> "Garanti süresi yarın sona eriyor."
            else -> "Garanti süresi bugün sona eriyor."
        }
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$title • Garanti hatırlatması")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        manager.notify((inputData.getLong(KEY_ID, 0L) % Int.MAX_VALUE).toInt() + days, notification)
        return Result.success()
    }

    companion object {
        private const val KEY_TITLE = "document_title"
        private const val KEY_DAYS = "days_before"
        private const val KEY_ID = "document_id"

        fun schedule(context: Context, id: Long, title: String, warrantyDate: String) {
            val parsed = runCatching {
                SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).apply { isLenient = false }.parse(warrantyDate)
            }.getOrNull() ?: return

            val now = System.currentTimeMillis()
            val expiry = Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (expiry.timeInMillis < now - TimeUnit.DAYS.toMillis(1)) return

            listOf(7, 1, 0).forEach { days ->
                val trigger = (expiry.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -days) }
                if (trigger.timeInMillis < now) {
                    val isExpiryToday = days == 0 &&
                        trigger.get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR) &&
                        trigger.get(Calendar.DAY_OF_YEAR) == Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                    if (!isExpiryToday) return@forEach
                }
                val delay = (trigger.timeInMillis - now).coerceAtLeast(0L)
                val request = OneTimeWorkRequestBuilder<WarrantyReminderWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf(KEY_TITLE to title, KEY_DAYS to days, KEY_ID to id))
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    "koru-warranty-$id-$days",
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        fun cancel(context: Context, id: Long) {
            listOf(7, 1, 0).forEach { days ->
                WorkManager.getInstance(context).cancelUniqueWork("koru-warranty-$id-$days")
            }
        }
    }
}
