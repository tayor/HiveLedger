package app.hiveledger.android.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.hiveledger.android.HiveLedgerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? HiveLedgerApplication
                if (app != null) {
                    val tasks = app.repository.getPendingTasksOnce()
                    app.reminderScheduler.rescheduleAll(tasks)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
