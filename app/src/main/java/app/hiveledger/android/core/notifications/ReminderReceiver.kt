package app.hiveledger.android.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.hiveledger.android.HiveLedgerApplication
import app.hiveledger.android.MainActivity
import app.hiveledger.android.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        val notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, taskId.toInt())

        when (action) {
            ReminderScheduler.ACTION_FIRE_REMINDER -> {
                showNotification(context, intent, taskId, notificationId)
            }
            ReminderScheduler.ACTION_MARK_DONE -> {
                if (taskId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val app = context.applicationContext as? HiveLedgerApplication
                            val db = app?.database
                            val task = db?.scheduledTaskDao()?.getByIdOnce(taskId)
                            if (task != null && !task.isCompleted) {
                                app.repository.toggleTaskCompleted(task)
                            }
                            NotificationManagerCompat.from(context).cancel(notificationId)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            ReminderScheduler.ACTION_SNOOZE_1D -> {
                if (taskId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val app = context.applicationContext as? HiveLedgerApplication
                            val db = app?.database
                            val task = db?.scheduledTaskDao()?.getByIdOnce(taskId)
                            if (task != null) {
                                app.repository.snoozeTaskOneDay(task)
                            }
                            NotificationManagerCompat.from(context).cancel(notificationId)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun showNotification(context: Context, intent: Intent, taskId: Long, notificationId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val scheduler = ReminderScheduler(context)
        scheduler.ensureChannelsCreated()

        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "HiveLedger Reminder"
        val notes = intent.getStringExtra(ReminderScheduler.EXTRA_NOTES) ?: "Scheduled apiary task"
        val hiveId = intent.getLongExtra(ReminderScheduler.EXTRA_HIVE_ID, -1L)
        val isHighPriority = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_HIGH_PRIORITY, false)

        val channelId = if (isHighPriority) {
            ReminderScheduler.CHANNEL_TREATMENTS
        } else {
            ReminderScheduler.CHANNEL_INSPECTIONS
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (hiveId > 0L) {
                putExtra(MainActivity.EXTRA_OPEN_HIVE_ID, hiveId)
            }
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId + 10_000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_SNOOZE_1D
            putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
            putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_MARK_DONE
            putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
            putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val donePending = PendingIntent.getBroadcast(
            context,
            notificationId + 30_000,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(notes)
            .setPriority(
                if (isHighPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.notif_action_open_hive), openPending)
            .addAction(0, context.getString(R.string.notif_action_snooze), snoozePending)
            .addAction(0, context.getString(R.string.notif_action_mark_done), donePending)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }
}
