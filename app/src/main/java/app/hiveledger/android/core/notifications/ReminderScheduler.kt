package app.hiveledger.android.core.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.hiveledger.android.R
import app.hiveledger.android.data.local.ScheduledTaskEntity
import app.hiveledger.android.data.repository.TaskAlarmHook

class ReminderScheduler(private val context: Context) : TaskAlarmHook {

    companion object {
        const val CHANNEL_INSPECTIONS = "hiveledger_inspections"
        const val CHANNEL_TREATMENTS = "hiveledger_treatments"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_HIVE_ID = "extra_hive_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTES = "extra_notes"
        const val EXTRA_IS_HIGH_PRIORITY = "extra_is_high_priority"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        const val ACTION_FIRE_REMINDER = "app.hiveledger.android.ACTION_FIRE_REMINDER"
        const val ACTION_MARK_DONE = "app.hiveledger.android.ACTION_MARK_DONE"
        const val ACTION_SNOOZE_1D = "app.hiveledger.android.ACTION_SNOOZE_1D"
    }

    fun ensureChannelsCreated() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            val inspectionChannel = NotificationChannel(
                CHANNEL_INSPECTIONS,
                context.getString(R.string.channel_inspections_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_inspections_desc)
            }

            val treatmentChannel = NotificationChannel(
                CHANNEL_TREATMENTS,
                context.getString(R.string.channel_treatments_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_treatments_desc)
            }

            nm.createNotificationChannel(inspectionChannel)
            nm.createNotificationChannel(treatmentChannel)
        }
    }

    override fun scheduleTaskAlarm(task: ScheduledTaskEntity) {
        if (task.isCompleted) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = maxOf(task.dueAt, System.currentTimeMillis() + 5_000L)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_HIVE_ID, task.hiveId ?: -1L)
            putExtra(EXTRA_TITLE, task.title)
            putExtra(EXTRA_NOTES, task.notes ?: task.taskType.label)
            putExtra(EXTRA_IS_HIGH_PRIORITY, task.taskType.isHighPriority)
            putExtra(EXTRA_NOTIFICATION_ID, task.notificationId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    override fun cancelTaskAlarm(notificationId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(notificationId)
    }

    fun rescheduleAll(tasks: List<ScheduledTaskEntity>) {
        ensureChannelsCreated()
        tasks.filter { !it.isCompleted }.forEach { scheduleTaskAlarm(it) }
    }
}
