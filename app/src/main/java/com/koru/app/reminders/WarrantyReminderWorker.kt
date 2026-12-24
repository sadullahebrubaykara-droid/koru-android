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
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val title = inputData.getString(KEY_TITLE) ?: "Kayıt"
        val days = inputData.getInt(KEY_DAYS, 0)
        val kind = inputData.getString(KEY_KIND) ?: KIND_WARRANTY
        val isReturn = kind == KIND_RETURN
        val isSubscription = kind == KIND_SUBSCRIPTION
        val channelId = "koru_deadline_reminders"

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "KORU tarih hatırlatmaları", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Garanti, iade ve abonelik yenileme tarihleri için hatırlatmalar"
                }
            )
        }

        val eventName = when {
            isSubscription -> "Abonelik yenilemesi"
            isReturn -> "İade süresi"
            else -> "Garanti süresi"
        }
        val message = when {
            isSubscription && days == 7 -> "Aboneliğin 7 gün sonra yenilenecek."
            isSubscription && days == 3 -> "Aboneliğin 3 gün sonra yenilenecek."
            isSubscription && days == 1 -> "Aboneliğin yarın yenilenecek."
            isSubscription -> "Aboneliğin bugün yenileniyor."
            days == 7 -> "$eventName bitimine 7 gün kaldı."
            days == 3 -> "$eventName bitimine 3 gün kaldı."
            days == 1 -> "$eventName yarın sona eriyor."
            else -> "$eventName bugün sona eriyor."
        }
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$title • $eventName")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        val id = inputData.getLong(KEY_ID, 0L)
        manager.notify(((id % 100000).toInt() * 10) + days + when { isReturn -> 1000000; isSubscription -> 2000000; else -> 0 }, notification)
        return Result.success()
    }

    companion object {
        private const val KEY_TITLE = "document_title"
        private const val KEY_DAYS = "days_before"
        private const val KEY_ID = "document_id"
        private const val KEY_KIND = "deadline_kind"
        private const val KIND_WARRANTY = "warranty"
        private const val KIND_RETURN = "return"
        private const val KIND_SUBSCRIPTION = "subscription"

        fun scheduleWarranty(context: Context, id: Long, title: String, date: String) {
            schedule(context, id, title, date, KIND_WARRANTY, listOf(7, 1, 0))
        }

        fun scheduleReturn(context: Context, id: Long, title: String, date: String) {
            schedule(context, id, title, date, KIND_RETURN, listOf(3, 1, 0))
        }

        fun scheduleSubscription(context: Context, id: Long, title: String, date: String) {
            schedule(context, id, title, date, KIND_SUBSCRIPTION, listOf(7, 3, 1, 0))
        }

        fun cancelSubscription(context: Context, id: Long) {
            listOf(7, 3, 1, 0).forEach { days ->
                WorkManager.getInstance(context).cancelUniqueWork("koru-$KIND_SUBSCRIPTION-$id-$days")
            }
        }

        private fun schedule(
            context: Context,
            id: Long,
            title: String,
            date: String,
            kind: String,
            reminderDays: List<Int>
        ) {
            val parsed = runCatching {
                SimpleDateFormat("dd.MM.yyyy", Locale("tr", "TR")).apply { isLenient = false }.parse(date)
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

            reminderDays.forEach { days ->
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
                    .setInputData(workDataOf(KEY_TITLE to title, KEY_DAYS to days, KEY_ID to id, KEY_KIND to kind))
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    "koru-$kind-$id-$days",
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        fun cancel(context: Context, id: Long) {
            listOf(KIND_WARRANTY to listOf(7, 1, 0), KIND_RETURN to listOf(3, 1, 0), KIND_SUBSCRIPTION to listOf(7, 3, 1, 0)).forEach { (kind, daysList) ->
                daysList.forEach { days ->
                    WorkManager.getInstance(context).cancelUniqueWork("koru-$kind-$id-$days")
                }
            }
        }
    }
}
