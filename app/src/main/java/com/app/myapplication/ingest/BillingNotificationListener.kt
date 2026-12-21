package com.app.myapplication.ingest

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.data.DetectedDraft
import com.app.myapplication.domain.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BillingNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = (extras.getString(Notification.EXTRA_BIG_TEXT)
            ?: extras.getString(Notification.EXTRA_TEXT) ?: "")
        if (title.isBlank() && text.isBlank()) return
        val allowedPrefixes = listOf(
            "com.android.vending", "com.google.android.play", "com.android.mms"
        )
        val lower = (title + " " + text).lowercase()
        val strongPhrases = listOf(
            "subscription", "renews", "charged", "invoice", "payment received", "trial ends"
        )
        val allowed = allowedPrefixes.any { pkg.startsWith(it) }
        val strong = strongPhrases.any { it in lower }
        if (!allowed && !strong) {
            // Parser is the gate; only allowlisted or strong-phrase sources pass here.
            return
        }
        val parsed = NotificationParser.parse(title, text, pkg) ?: return
        val cleanTitle = title.take(200)
        val cleanText = text.take(500)
        // Notification key (when exposed) participates in the dedupe window so reposts of
        // the same notification do not create draft storms, while distinct notifications with
        // identical marketing copy from the same source still stay separate within the window.
        val notificationKey = runCatching { sbn.key }.getOrNull()?.take(200)
        val windowMs = 10 * 60 * 1000L
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(applicationContext).detectedDraftDao()
                val since = System.currentTimeMillis() - windowMs
                if (dao.existsSimilarFromSource(cleanTitle, cleanText, pkg, since) > 0) return@launch
                if (!notificationKey.isNullOrBlank() && notificationKey == lastKey && System.currentTimeMillis() - lastKeyAt < 60_000L) return@launch
                lastKey = notificationKey ?: ""
                lastKeyAt = System.currentTimeMillis()
                dao.insert(
                    DetectedDraft(
                        title = cleanTitle,
                        text = cleanText,
                        sourcePackage = pkg,
                        parsedName = parsed.name,
                        parsedCostMinor = parsed.costMinor,
                        parsedCurrencyCode = parsed.currencyCode,
                        parsedEpochDay = parsed.epochDay,
                        createdAtEpochMs = System.currentTimeMillis(),
                        status = "pending"
                    )
                )
            } catch (_: Exception) {
                // Listener must never crash the host app; swallow quietly.
            }
        }
    }

    companion object {
        @Volatile private var lastKey: String = ""
        @Volatile private var lastKeyAt: Long = 0L
    }
}
