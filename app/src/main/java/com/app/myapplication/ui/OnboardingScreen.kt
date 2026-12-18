package com.app.myapplication.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.app.myapplication.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun OnboardingScreen(vm: AppViewModel, onDone: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }
    val pages = listOf(
        Triple(stringResource(R.string.ob1_title), stringResource(R.string.ob1_body), stringResource(R.string.ob_bullet_1)),
        Triple(stringResource(R.string.ob2_title), stringResource(R.string.ob2_body), stringResource(R.string.ob_bullet_2)),
        Triple(stringResource(R.string.ob3_title), stringResource(R.string.ob3_body), stringResource(R.string.ob_bullet_3))
    )
    fun sampleItem() = when (page) {
        0 -> RenewalItem(id = -1, name = "Music Stream", category = RenewalCategory.SUBSCRIPTION, costMinor = 1199, currencyCode = "USD", startEpochDay = LocalDate.now().minusMonths(1).toEpochDay(), nextRenewalEpochDay = LocalDate.now().plusDays(2).toEpochDay(), recurrence = Recurrence.MONTHLY, reminderLeadDays = 2, isActive = true)
        1 -> RenewalItem(id = -2, name = "Design App Trial", category = RenewalCategory.TRIAL, costMinor = 0, currencyCode = "USD", startEpochDay = LocalDate.now().toEpochDay(), nextRenewalEpochDay = LocalDate.now().plusDays(5).toEpochDay(), recurrence = Recurrence.ONE_TIME, reminderLeadDays = 2, isActive = true)
        else -> RenewalItem(id = -3, name = "Gym Membership", category = RenewalCategory.SUBSCRIPTION, costMinor = 4000, currencyCode = "USD", startEpochDay = LocalDate.now().minusMonths(3).toEpochDay(), nextRenewalEpochDay = LocalDate.now().plusDays(19).toEpochDay(), recurrence = Recurrence.MONTHLY, reminderLeadDays = 2, isActive = false)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.ob_eyebrow), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(pages[page].first, style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 36.sp), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        Text(pages[page].second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Box(
                Modifier.size(22.dp).clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text("✓", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.size(10.dp))
            Text(pages[page].third, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(24.dp))
        AnimatedContent(
            targetState = page,
            transitionSpec = { (fadeIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) + slideInVertically(spring(stiffness = Spring.StiffnessLow)) { it / 6 }) togetherWith (fadeOut(spring(stiffness = Spring.StiffnessMedium)) + slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { -it / 6 }) },
            label = "onboardingPage"
        ) { currentPage ->
            Column {
                RenewalCard(sampleItem(), onClick = {})
                if (currentPage == 0) {
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clayHero(),
                shape = com.app.myapplication.ui.theme.AppCardShapes.hero,
                color = androidx.compose.ui.graphics.Color.Transparent
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(stringResource(R.string.ob_story_title, com.app.myapplication.domain.MoneyUtils.format(1199L, "USD")), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.ob_story_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(stringResource(R.string.ob_story_chip), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
                }
            }
            }
        }
        if (page == pages.lastIndex && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, com.app.myapplication.ui.theme.AppCardShapes.card),
                shape = com.app.myapplication.ui.theme.AppCardShapes.card,
                color = if (notifGranted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        if (notifGranted) stringResource(R.string.ob_notif_allowed) else stringResource(R.string.ob_notif_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (notifGranted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    if (!notifGranted) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.ob_notif_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        androidx.compose.material3.FilledTonalButton(
                            onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.allow_notifications), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pages.indices.forEach { i ->
                val width by animateDpAsState(if (i == page) 22.dp else 8.dp, label = "dot")
                Box(Modifier.size(width = width, height = 8.dp).clip(RoundedCornerShape(999.dp)).background(if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Spacer(Modifier.height(20.dp))
        if (page != pages.lastIndex) {
            Button(onClick = { page++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = com.app.myapplication.ui.theme.AppCardShapes.button) { Text(stringResource(R.string.ob_next), style = MaterialTheme.typography.labelLarge) }
            TextButton(onClick = { scope.launch { vm.settings.setOnboardingDone(true) }; onDone() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.ob_skip)) }
        } else {
            Button(onClick = { scope.launch { vm.settings.setOnboardingDone(true) }; onDone() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = com.app.myapplication.ui.theme.AppCardShapes.button) { Text(stringResource(R.string.ob_start), style = MaterialTheme.typography.labelLarge) }
        }
    }
}
