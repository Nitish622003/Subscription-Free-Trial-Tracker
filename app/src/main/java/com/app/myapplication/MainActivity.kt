package com.app.myapplication

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.notifications.ReminderWorker
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.effects.AuroraBackdrop
import com.app.myapplication.ui.design.theme.AccentId
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeId
import com.app.myapplication.ui.design.theme.RenewalsTheme
import com.app.myapplication.ui.design.theme.SurfaceEffectId
import com.app.myapplication.ui.design.theme.rememberReducedMotion
import com.app.myapplication.ui.design.theme.toColor
import com.app.myapplication.ui.screens.LockScreen
import com.app.myapplication.ui.shell.RenewalApp
import kotlinx.coroutines.flow.first

// FragmentActivity (not ComponentActivity) is required by androidx.biometric prompt APIs.
class MainActivity : FragmentActivity() {
    private var deepLinkItemId by mutableStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.ensureChannel(this)
        deepLinkItemId = intent?.getLongExtra(EXTRA_ITEM_ID, 0L) ?: 0L
        setContent {
            val vm: AppViewModel = viewModel()
            val themeMode by vm.settings.themeMode.collectAsState(initial = SettingsRepository.THEME_SYSTEM)
            val themeKey by vm.settings.appThemeKey.collectAsState(initial = AppThemeId.SAGE.key)
            val accentKey by vm.settings.accentKey.collectAsState(initial = AccentId.DEFAULT.key)
            val effectKey by vm.settings.surfaceEffectKey.collectAsState(initial = SurfaceEffectId.GLASS.key)
            val systemDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                SettingsRepository.THEME_LIGHT -> false
                SettingsRepository.THEME_DARK -> true
                else -> systemDark
            }
            val reducedMotion = rememberReducedMotion()
            RenewalsTheme(
                themeKey = themeKey,
                accentKey = accentKey,
                effectKey = effectKey,
                darkTheme = dark,
                reducedMotion = reducedMotion
            ) {
                val lockEnabled by vm.settings.appLockEnabled.collectAsState(initial = false)
                val pinHash by vm.settings.pinHash.collectAsState(initial = "")
                // ViewModel-scoped so rotation keeps the unlocked session but process death re-locks.
                val lockGate: LockGateState = viewModel()
                LaunchedEffect(Unit) {
                    if (!lockGate.resolved) {
                        val enabled = vm.settings.appLockEnabled.first()
                        vm.settings.pinHash.first()
                        lockGate.unlocked = !enabled
                        lockGate.resolved = true
                    }
                }

                // Re-lock after a short grace period when returning from the background,
                // not only on cold start.
                val lifecycleOwner = LocalLifecycleOwner.current
                var leftAt by remember { mutableLongStateOf(0L) }
                DisposableEffect(lifecycleOwner, lockGate.resolved, lockEnabled) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> leftAt = SystemClock.elapsedRealtime()
                            Lifecycle.Event.ON_START -> {
                                if (lockGate.resolved && lockEnabled && leftAt != 0L &&
                                    SystemClock.elapsedRealtime() - leftAt >= RELOCK_GRACE_MS
                                ) {
                                    lockGate.unlocked = false
                                }
                                leftAt = 0L
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val showLock = lockGate.resolved && lockEnabled && !lockGate.unlocked
                if (!lockGate.resolved) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AppTheme.tokens.background.toColor())
                    )
                } else if (showLock) {
                    AuroraBackdrop(modifier = Modifier.fillMaxSize()) {
                        LockScreen(
                            activity = this@MainActivity,
                            pinHash = pinHash,
                            onUnlocked = { lockGate.unlocked = true }
                        )
                    }
                } else {
                    RenewalApp(
                        vm = vm,
                        deepLinkItemId = deepLinkItemId.takeIf { it != 0L },
                        onDeepLinkConsumed = { deepLinkItemId = 0L }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkItemId = intent.getLongExtra(EXTRA_ITEM_ID, 0L)
    }

    private companion object {
        const val EXTRA_ITEM_ID = "item_id"
        const val RELOCK_GRACE_MS = 15_000L
    }
}

/**
 * Session-only unlock state. Living in a ViewModel means a configuration change keeps the
 * session unlocked, while process death always starts locked again.
 */
class LockGateState : ViewModel() {
    var resolved by mutableStateOf(false)
    var unlocked by mutableStateOf(false)
}
