package com.app.myapplication.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.widget.updateAllWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MarkPaidReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("item_id", 0L)
        if (id == 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(context).renewalDao()
                val item = dao.getById(id)
                if (item != null) {
                    // Same anchoring rules as the in-app path so both stay in sync.
                    val advanced = RenewalAnchor.advance(item, item.nextRenewalDate)
                    val updated = if (advanced == null) {
                        item.copy(isActive = false)
                    } else {
                        item.copy(nextRenewalEpochDay = RenewalAnchor.rollForward(item, advanced).toEpochDay())
                    }
                    dao.update(updated)
                    if (updated.isActive) ReminderScheduler.schedule(context, updated) else ReminderScheduler.cancel(context, updated.id)
                    updateAllWidgets(context)
                }
                NotificationManagerCompat.from(context).cancel(id.toInt())
            } finally { pending.finish() }
        }
    }
}

class SnoozeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("item_id", 0L)
        val days = intent.getIntExtra("snooze_days", 1).coerceIn(1, 30)
        if (id == 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val item = AppDatabase.getInstance(context).renewalDao().getById(id)
                if (item != null) {
                    val target = java.time.LocalDate.now().plusDays(days.toLong())
                        .atTime(java.time.LocalTime.of(9, 0))
                        .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val delay = (target - System.currentTimeMillis()).coerceAtLeast(days * 24L * 60L * 60L * 1000L)
                    ReminderScheduler.scheduleWithDelay(context, item, delay)
                }
                NotificationManagerCompat.from(context).cancel(id.toInt())
            } finally { pending.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val items = AppDatabase.getInstance(context).renewalDao().getActive()
                ReminderScheduler.rescheduleAll(context, items)
            } finally { pending.finish() }
        }
    }
}
