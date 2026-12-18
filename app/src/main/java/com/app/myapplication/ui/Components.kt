package com.app.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.theme.AppCardShapes
import com.app.myapplication.ui.theme.MyApplicationTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Locale aware date formatter. Derived from the observable configuration so it follows
 * system language changes without an app restart (lint NonObservableLocale safe).
 */
@Composable
fun rememberDateFormatter(pattern: String = "d MMM yyyy"): DateTimeFormatter {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val locale = androidx.core.os.ConfigurationCompat.getLocales(configuration).get(0)
        ?: java.util.Locale.ROOT
    return androidx.compose.runtime.remember(locale, pattern) { DateTimeFormatter.ofPattern(pattern, locale) }
}

/** Date formatter that tracks the current locale. Must be read from a composable scope. */
val DateFmt: DateTimeFormatter
    @Composable get() = rememberDateFormatter()

@Composable
fun RenewalCategory.localizedLabel(): String = stringResource(
    when (this) {
        RenewalCategory.SUBSCRIPTION -> R.string.cat_subscription
        RenewalCategory.TRIAL -> R.string.cat_trial
        RenewalCategory.WARRANTY -> R.string.cat_warranty
        RenewalCategory.INSURANCE -> R.string.cat_insurance
        RenewalCategory.OTHER -> R.string.cat_other
    }
)

@Composable
fun Recurrence.localizedLabel(): String = stringResource(
    when (this) {
        Recurrence.WEEKLY -> R.string.rec_weekly
        Recurrence.MONTHLY -> R.string.rec_monthly
        Recurrence.YEARLY -> R.string.rec_yearly
        Recurrence.CUSTOM_DAYS -> R.string.rec_custom
        Recurrence.ONE_TIME -> R.string.rec_one_time
    }
)

@Composable
fun localizedRelativeLabel(days: Long): String = when {
    days < 0 -> pluralStringResource(R.plurals.days_overdue_count, (-days).toInt(), (-days).toInt())
    days == 0L -> stringResource(R.string.rel_today)
    days == 1L -> stringResource(R.string.rel_tomorrow)
    else -> pluralStringResource(R.plurals.days_in_count, days.toInt(), days.toInt())
}

@Composable
fun localizedDaysLabel(days: Int): String = pluralStringResource(R.plurals.days_count, days, days)

@Composable
fun localizedItemsLabel(count: Int): String = pluralStringResource(R.plurals.items_count, count, count)

@Composable
fun localizedChargesLabel(count: Int): String = pluralStringResource(R.plurals.charges_count, count, count)

/** Compact per currency totals: first two entries, then "and N more". Keeps headers from wrapping. */
@Composable
fun compactCurrencyTotals(totals: Map<String, Long>, maxShown: Int = 2): String {
    if (totals.isEmpty()) return ""
    val sorted = totals.entries.sortedByDescending { it.value }
    val shown = sorted.take(maxShown).joinToString(" · ") { (currency, minor) -> MoneyUtils.format(minor, currency) }
    val rest = sorted.size - maxShown
    return if (rest <= 0) shown else shown + " " + if (rest == 1) stringResource(R.string.currency_more_one, rest) else stringResource(R.string.currency_more_many, rest)
}

internal fun categoryColors(scheme: ColorScheme, category: RenewalCategory): Pair<Color, Color> = when (category) {
    RenewalCategory.SUBSCRIPTION, RenewalCategory.INSURANCE -> scheme.primaryContainer to scheme.onPrimaryContainer
    RenewalCategory.TRIAL -> scheme.tertiaryContainer to scheme.onTertiaryContainer
    RenewalCategory.WARRANTY -> scheme.secondaryContainer to scheme.onSecondaryContainer
    RenewalCategory.OTHER -> scheme.surfaceVariant to scheme.onSurfaceVariant
}

@Composable
fun CategoryPill(category: RenewalCategory, modifier: Modifier = Modifier) {
    val (bg, fg) = categoryColors(MaterialTheme.colorScheme, category)
    Surface(modifier = modifier, shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            category.localizedLabel().uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RenewalCard(item: RenewalItem, onClick: () -> Unit, onMarkPaid: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val (tileBg, tileFg) = categoryColors(scheme, item.category)
    val container = if (!item.isActive) scheme.surfaceVariant else scheme.surface
    val nameColor = if (!item.isActive) scheme.onSurfaceVariant else scheme.onSurface
    val pillBg: Color
    val pillFg: Color
    val pillText: String
    val pausedLabel = stringResource(R.string.paused_label)
    val cancelledLabel = stringResource(R.string.cancelled_label)
    val inactiveLabel = if (item.isCancelled) cancelledLabel else pausedLabel
    val recurrenceText = item.recurrence.localizedLabel()
    if (!item.isActive) {
        pillBg = scheme.surface; pillFg = scheme.onSurfaceVariant; pillText = inactiveLabel
    } else if (days <= 2) {
        pillBg = scheme.errorContainer; pillFg = scheme.onErrorContainer; pillText = localizedRelativeLabel(days)
    } else if (days <= 7) {
        pillBg = scheme.tertiaryContainer; pillFg = scheme.onTertiaryContainer; pillText = localizedRelativeLabel(days)
    } else {
        pillBg = scheme.surfaceVariant; pillFg = scheme.onSurfaceVariant; pillText = localizedRelativeLabel(days)
    }
    val meta = buildString {
        append(recurrenceText)
        if (item.costMinor > 0) append(" · ").append(item.currencyCode)
        if (!item.isActive) append(" · ").append(inactiveLabel)
    }
    val urgentBorder = if (item.isActive && days in 0..2) scheme.error else scheme.outlineVariant
    val urgentWidth = if (item.isActive && days in 0..2) 1.5.dp else 1.dp
    val cardElevation = if (item.isActive) 2.dp else 0.dp
    val haptics = LocalHapticFeedback.current
    val cardDescription = stringResource(R.string.a11y_card_summary, item.name, localizedRelativeLabel(days), if (item.costMinor > 0) MoneyUtils.format(item.costMinor, item.currencyCode) else stringResource(R.string.free_label))
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(targetValue = if (isPressed) 0.985f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow), label = "cardPress")
    Card(
        onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onClick() },
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = pressScale; scaleY = pressScale }.shadow(cardElevation, AppCardShapes.elevated, ambientColor = scheme.onSurface.copy(alpha = 0.08f), spotColor = scheme.onSurface.copy(alpha = 0.08f)).border(urgentWidth, urgentBorder, AppCardShapes.elevated).semantics { contentDescription = cardDescription; role = Role.Button },
        shape = AppCardShapes.elevated,
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation, pressedElevation = cardElevation),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(50.dp).background(tileBg, AppCardShapes.tile),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (!item.isActive) scheme.onSurfaceVariant else tileFg,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = nameColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.size(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (item.costMinor > 0) {
                        Text(MoneyUtils.format(item.costMinor, item.currencyCode), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (item.isActive) scheme.primary else nameColor, maxLines = 1)
                        Text(item.currencyCode, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text(stringResource(R.string.free_label), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(999.dp), color = pillBg) {
                    Text(pillText, style = MaterialTheme.typography.labelMedium, color = pillFg, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(item.nextRenewalDate.format(DateFmt), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                if (onMarkPaid != null && item.isActive) {
                    Spacer(Modifier.size(10.dp))
                    FilledTonalButton(
                        onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onMarkPaid() },
                        modifier = Modifier.height(48.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text(if (item.category == RenewalCategory.TRIAL) stringResource(R.string.mark_ended) else stringResource(R.string.mark_paid), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 18.dp, height = 3.dp).background(MaterialTheme.colorScheme.primary, AppCardShapes.pill))
        Spacer(Modifier.size(8.dp))
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.9.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EmptyState(title: String, body: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(76.dp).clayHero(),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.height(48.dp).fillMaxWidth(),
                shape = AppCardShapes.button
            ) { Text(actionLabel, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

private fun previewItem(name: String, category: RenewalCategory, recurrence: Recurrence, costMinor: Long, daysFromNow: Long, active: Boolean = true) = RenewalItem(
    id = 1,
    name = name,
    category = category,
    costMinor = costMinor,
    currencyCode = "USD",
    startEpochDay = LocalDate.now().minusMonths(2).toEpochDay(),
    nextRenewalEpochDay = LocalDate.now().plusDays(daysFromNow).toEpochDay(),
    recurrence = recurrence,
    reminderLeadDays = 2,
    isActive = active
)

@Preview(name = "RenewalCard light", showBackground = true)
@Composable
private fun RenewalCardPreviewLight() {
    MyApplicationTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RenewalCard(previewItem("Music Stream", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 1199, 2), onClick = {}, onMarkPaid = {})
            RenewalCard(previewItem("Design Trial", RenewalCategory.TRIAL, Recurrence.ONE_TIME, 0, 5), onClick = {}, onMarkPaid = {})
            RenewalCard(previewItem("Gym Membership", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 4000, 19, active = false), onClick = {})
        }
    }
}

@Preview(name = "RenewalCard dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RenewalCardPreviewDark() {
    MyApplicationTheme(darkTheme = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RenewalCard(previewItem("Music Stream", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 1199, 2), onClick = {}, onMarkPaid = {})
            RenewalCard(previewItem("Design Trial", RenewalCategory.TRIAL, Recurrence.ONE_TIME, 0, 5), onClick = {}, onMarkPaid = {})
            RenewalCard(previewItem("Home Insurance", RenewalCategory.INSURANCE, Recurrence.YEARLY, 30000, 42), onClick = {}, onMarkPaid = {})
        }
    }
}

@Preview(name = "Phone", device = Devices.PHONE, showBackground = true)
@Preview(name = "Phone dark", device = Devices.PHONE, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Foldable", device = Devices.FOLDABLE, showBackground = true)
@Preview(name = "Tablet", device = Devices.TABLET, showBackground = true)
@Preview(name = "Desktop", device = Devices.DESKTOP, showBackground = true)
annotation class FormFactorPreviews

@FormFactorPreviews
@Composable
private fun RenewalCardFormFactorPreview() {
    MyApplicationTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RenewalCard(previewItem("Music Stream", RenewalCategory.SUBSCRIPTION, Recurrence.MONTHLY, 1199, 2), onClick = {}, onMarkPaid = {})
            RenewalCard(previewItem("Design Trial", RenewalCategory.TRIAL, Recurrence.ONE_TIME, 0, 5), onClick = {}, onMarkPaid = {})
        }
    }
}
