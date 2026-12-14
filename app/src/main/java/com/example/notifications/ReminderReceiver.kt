package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.ReminderRepository
import com.example.data.model.ReminderRepeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ReminderRepository(AppDatabase.getInstance(appContext).reminderDao())
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        val activeReminders = repo.getEnabledReminders()
                        val now = System.currentTimeMillis()
                        activeReminders.forEach { reminder ->
                            val targetTrigger = if (reminder.nextTriggerAtMillis > now) {
                                reminder.nextTriggerAtMillis
                            } else {
                                val next = ReminderScheduler.computeNextRecurringTrigger(
                                    reminder.nextTriggerAtMillis,
                                    reminder.repeatInterval,
                                    now
                                )
                                if (next != null) {
                                    val updated = reminder.copy(nextTriggerAtMillis = next)
                                    repo.update(updated)
                                    next
                                } else {
                                    null
                                }
                            }
                            if (targetTrigger != null) {
                                ReminderScheduler.scheduleReminder(
                                    appContext,
                                    reminder.copy(nextTriggerAtMillis = targetTrigger)
                                )
                            } else {
                                repo.update(reminder.copy(isEnabled = false))
                            }
                        }
                    }

                    ACTION_TRIGGER_REMINDER -> {
                        val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
                        val fallbackTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
                        val fallbackNotes = intent.getStringExtra(ReminderScheduler.EXTRA_NOTES).orEmpty()
                        val fallbackType = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE).orEmpty()

                        val stored = if (id > 0L) repo.getById(id) else null
                        if (stored != null && !stored.isEnabled) {
                            return@launch
                        }

                        val title = stored?.title?.ifBlank { fallbackTitle } ?: fallbackTitle
                        val notes = stored?.notes ?: fallbackNotes
                        val typeKey = stored?.type?.key ?: fallbackType

                        if (title.isNotBlank()) {
                            ReminderScheduler.showReminderNotification(
                                context = appContext,
                                reminderId = if (id > 0L) id else System.currentTimeMillis(),
                                title = title,
                                notes = notes,
                                typeKey = typeKey
                            )
                        }

                        if (stored != null) {
                            if (stored.repeatInterval == ReminderRepeat.ONCE) {
                                repo.update(stored.copy(isEnabled = false))
                            } else {
                                val nextTrigger = ReminderScheduler.computeNextRecurringTrigger(
                                    stored.nextTriggerAtMillis,
                                    stored.repeatInterval
                                )
                                if (nextTrigger != null) {
                                    val updated = stored.copy(nextTriggerAtMillis = nextTrigger)
                                    repo.update(updated)
                                    ReminderScheduler.scheduleReminder(appContext, updated)
                                }
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.example.action.TRIGGER_REMINDER"
    }
}
