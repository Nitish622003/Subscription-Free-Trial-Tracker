package com.app.myapplication.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.data.RenewalRepository
import com.app.myapplication.domain.Validation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class MarkPaidReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("item_id", 0L)
        if (id <= 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Shared repository path: stamps sync fields, advances the anchored date,
                // reschedules/cancels work and refreshes every widget together.
                val repo = RenewalRepository(context)
                val item = repo.getById(id)
                if (item != null) repo.markPaid(item)
                ReminderWorker.cancelNotification(context, id)
            } finally {
                pending.finish()
            }
        }
    }
}

class SnoozeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("item_id", 0L)
        val days = intent.getIntExtra("snooze_days", 1).coerceIn(1, 30)
        if (id <= 0L) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val item = AppDatabase.getInstance(context).renewalDao().getById(id)
                if (item != null && item.isActive && !item.isCancelled &&
                    Validation.validateName(item.name) == null &&
                    item.costMinor in 0L..Validation.MAX_COST_MINOR
                ) {
                    val target = LocalDate.now().plusDays(days.toLong())
                        .atTime(LocalTime.of(9, 0))
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val delay = (target - System.currentTimeMillis()).coerceAtLeast(days * 24L * 60L * 60L * 1000L)
                    ReminderScheduler.scheduleWithDelay(context, item, delay)
                }
                ReminderWorker.cancelNotification(context, id)
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Boot, timezone/time changes (the 9:00 AM trigger is local), date rollover and app
        // updates can all make existing WorkManager delays wrong - reconcile them all.
        if (intent.action !in RESCHEDULE_ACTIONS) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Reschedule reconciliation cancels work for items that became inactive
                // while the device was off before scheduling active items.
                val items = AppDatabase.getInstance(context).renewalDao().getAllOnce()
                ReminderScheduler.rescheduleAll(context, items)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
