package com.app.myapplication.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun OnboardingScreen(vm: AppViewModel, onDone: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val pages = listOf(
        "Never get charged again" to "We warn you before free trials end and subscriptions renew — so there are no surprise charges.",
        "Add in seconds" to "Pick a popular service, or create a custom item. Set the price, date, and how early we remind you.",
        "Private by design" to "Everything stays on your phone. No account, no bank linking, no ads. You can export a backup anytime from Settings."
    )
    fun sampleItem() = when (page) {
        0 -> RenewalItem(id = -1, name = "Music Stream", category = RenewalCategory.SUBSCRIPTION, costMinor = 1199, currencyCode = "USD", startEpochDay = LocalDate.now().minusMonths(1).toEpochDay(), nextRenewalEpochDay = LocalDate.now().plusDays(2).toEpochDay(), recurrence = Recurrence.MONTHLY, reminderLeadDays = 2, isActive = true)
        1 -> RenewalItem(id = -2, name = "Design App Trial", category = RenewalCategory.TRIAL, costMinor = 0, currencyCode = "USD", startEpochDay = LocalDate.now().toEpochDay(), nextRenewalEpochDay = LocalDate.now().plusDays(5).toEpochDay(), recurrence = Recurrence.ONE_TIME, reminderLeadDays = 2, isActive = true)
        else -> RenewalItem(id = -3, name = "Gym Membership", category = RenewalCategory.SUBSCRIPTION, costMinor = 4000, currencyCode = "USD", startEpochDay = LocalDate.now().minusMonths(3).toEpochDay(), nextRenewalEpochDay = LocalDate.now().plusDays(19).toEpochDay(), recurrence = Recurrence.MONTHLY, reminderLeadDays = 2, isActive = false)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Text("RENEWAL TRACKER", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(pages[page].first, style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 36.sp), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        Text(pages[page].second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        RenewalCard(sampleItem(), onClick = {})
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pages.indices.forEach { i ->
                val width by animateDpAsState(if (i == page) 22.dp else 8.dp, label = "dot")
                Box(Modifier.size(width = width, height = 8.dp).clip(RoundedCornerShape(999.dp)).background(if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Spacer(Modifier.height(20.dp))
        if (page != pages.lastIndex) {
            Button(onClick = { page++ }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Next", style = MaterialTheme.typography.labelLarge) }
            TextButton(onClick = { scope.launch { vm.settings.setOnboardingDone(true) }; onDone() }, modifier = Modifier.fillMaxWidth()) { Text("Skip") }
        } else {
            Button(onClick = { scope.launch { vm.settings.setOnboardingDone(true) }; onDone() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Get started", style = MaterialTheme.typography.labelLarge) }
        }
    }
}
