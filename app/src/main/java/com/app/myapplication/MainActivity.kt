package com.app.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.app.myapplication.notifications.ReminderWorker
import com.app.myapplication.ui.RenewalApp
import com.app.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private var deepLinkItemId by mutableStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.ensureChannel(this)
        deepLinkItemId = intent?.getLongExtra("item_id", 0L) ?: 0L
        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    RenewalApp(deepLinkItemId = deepLinkItemId.takeIf { it != 0L }, onDeepLinkConsumed = { deepLinkItemId = 0L })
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
