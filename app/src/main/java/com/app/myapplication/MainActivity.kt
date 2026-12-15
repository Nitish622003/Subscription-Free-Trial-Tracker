package com.app.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.app.myapplication.notifications.ReminderWorker
import com.app.myapplication.ui.LockScreen
import com.app.myapplication.ui.RenewalApp
import com.app.myapplication.data.SettingsRepository as AppSettings
import com.app.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.first

// FragmentActivity (not ComponentActivity) is required by androidx.biometric prompt APIs.
class MainActivity : FragmentActivity() {
    private var deepLinkItemId by mutableStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.ensureChannel(this)
        deepLinkItemId = intent?.getLongExtra("item_id", 0L) ?: 0L
        setContent {
            val appSettings = remember { AppSettings(applicationContext) }
            val storedThemeMode by appSettings.themeMode.collectAsState(initial = AppSettings.THEME_SYSTEM)
            val storedAppTheme by appSettings.appThemeKey.collectAsState(initial = "sage")
            val appTheme = com.app.myapplication.ui.theme.AppThemeId.fromKey(storedAppTheme)
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val dark = when (storedThemeMode) {
                AppSettings.THEME_LIGHT -> false
                AppSettings.THEME_DARK -> true
                else -> systemDark
            }
            MyApplicationTheme(darkTheme = dark, appTheme = appTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val settings = appSettings
                    val lockEnabled by settings.appLockEnabled.collectAsState(initial = false)
                    val pinHash by settings.pinHash.collectAsState(initial = "")
                    var unlocked by remember { mutableStateOf(false) }
                    var decided by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        // Resolve once so first frame never flashes content when locked.
                        val enabled = settings.appLockEnabled.first()
                        unlocked = !enabled
                        decided = true
                    }
                    if (!decided) {
                        // brief blank paper frame while settings load (no content flash)
                    } else if (lockEnabled && !unlocked) {
                        LockScreen(activity = this@MainActivity, pinHash = pinHash) { unlocked = true }
                    } else {
                        RenewalApp(deepLinkItemId = deepLinkItemId.takeIf { it != 0L }, onDeepLinkConsumed = { deepLinkItemId = 0L })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkItemId = intent.getLongExtra("item_id", 0L)
    }
}
