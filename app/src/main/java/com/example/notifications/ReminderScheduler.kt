package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ReminderItem
import com.example.data.model.ReminderRepeat
import com.example.data.model.ReminderType
import java.util.Calendar

object ReminderScheduler {

    const val CHANNEL_ID = "tb_scan_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_NOTES = "extra_notes"
    const val EXTRA_TYPE = "extra_type"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleReminder(context: Context, reminder: ReminderItem) {
        if (!reminder.isEnabled) {
            cancelReminder(context, reminder.id)
            return
        }
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBroadcastPendingIntent(
            context = context,
            reminderId = reminder.id,
            title = reminder.title,
            notes = reminder.notes,
            type = reminder.type.key
        )
        val triggerAt = maxOf(reminder.nextTriggerAtMillis, System.currentTimeMillis() + 5_000L)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildBroadcastPendingIntent(
            context = context,
            reminderId = reminderId,
            title = "",
            notes = "",
            type = ReminderType.COUGH_RESCREEN.key
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun showReminderNotification(
        context: Context,
        reminderId: Long,
        title: String,
        notes: String,
        typeKey: String
    ) {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val defaultBody = when (ReminderType.fromKey(typeKey)) {
            ReminderType.COUGH_RESCREEN -> context.getString(R.string.notification_default_rescreen)
            ReminderType.MEDICATION -> context.getString(R.string.notification_default_medication)
            ReminderType.DOCTOR_VISIT -> context.getString(R.string.notification_default_doctor)
        }
        val bodyText = notes.ifBlank { defaultBody }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_lung)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (reminderId.toInt() and 0x7FFFFFFF).coerceAtLeast(1001),
                notification
            )
        }
    }

    private fun buildBroadcastPendingIntent(
        context: Context,
        reminderId: Long,
        title: String,
        notes: String,
        type: String
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTES, notes)
            putExtra(EXTRA_TYPE, type)
        }
        return PendingIntent.getBroadcast(
            context,
            (reminderId.toInt() and 0x7FFFFFFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun computeInitialTriggerMillis(
        hourOfDay: Int,
        minute: Int,
        daysOffset: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, daysOffset.coerceAtLeast(0))
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun computeNextRecurringTrigger(
        currentTriggerMillis: Long,
        repeat: ReminderRepeat,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val days = repeat.intervalDays ?: return null
        val stepMs = days * 24L * 60L * 60L * 1000L
        var next = currentTriggerMillis + stepMs
        while (next <= nowMillis) {
            next += stepMs
        }
        return next
    }
}
