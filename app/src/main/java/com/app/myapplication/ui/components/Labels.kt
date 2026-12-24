package com.app.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.theme.ARGB_BLACK
import com.app.myapplication.ui.theme.ARGB_WHITE
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.blendArgb
import com.app.myapplication.ui.theme.toColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------------
// Localized labels (single source for migrated screens)
// ---------------------------------------------------------------------------

@Composable
fun categoryLabel(category: RenewalCategory): String = stringResource(
    when (category) {
        RenewalCategory.SUBSCRIPTION -> R.string.cat_subscription
        RenewalCategory.TRIAL -> R.string.cat_trial
        RenewalCategory.WARRANTY -> R.string.cat_warranty
        RenewalCategory.INSURANCE -> R.string.cat_insurance
        RenewalCategory.OTHER -> R.string.cat_other
    }
)

@Composable
fun categoryLabel(categoryKey: String): String = categoryLabel(
    runCatching { RenewalCategory.valueOf(categoryKey) }.getOrDefault(RenewalCategory.OTHER)
)

@Composable
fun recurrenceLabel(recurrence: Recurrence): String = stringResource(
    when (recurrence) {
        Recurrence.WEEKLY -> R.string.rec_weekly
        Recurrence.MONTHLY -> R.string.rec_monthly
        Recurrence.YEARLY -> R.string.rec_yearly
        Recurrence.CUSTOM_DAYS -> R.string.rec_custom
        Recurrence.ONE_TIME -> R.string.rec_one_time
    }
)

@Composable
fun relativeLabel(days: Long): String = when {
    days < 0 -> pluralStringResource(R.plurals.days_overdue_count, (-days).toInt(), (-days).toInt())
    days == 0L -> stringResource(R.string.rel_today)
    days == 1L -> stringResource(R.string.rel_tomorrow)
    else -> pluralStringResource(R.plurals.days_in_count, days.toInt(), days.toInt())
}

@Composable
fun itemsLabel(count: Int): String = pluralStringResource(R.plurals.items_count, count, count)

@Composable
fun daysLabel(days: Int): String = pluralStringResource(R.plurals.days_count, days, days)

@Composable
fun chargesLabel(count: Int): String = pluralStringResource(R.plurals.charges_count, count, count)

/** Compact per-currency totals: biggest entries joined with the localized pair separator, then "and N more". */
@Composable
fun compactCurrencyTotals(totals: Map<String, Long>, maxShown: Int = 2): String {
    if (totals.isEmpty() || maxShown <= 0) return ""
    val sorted = totals.entries.sortedByDescending { it.value }
    val shown = sorted.take(maxShown).map { (currency, minor) -> MoneyUtils.format(minor, currency) }
    val joined = shown.drop(1).fold(shown.first()) { acc, value ->
        stringResource(R.string.compact_currency_pair, acc, value)
    }
    val rest = sorted.size - maxShown
    return if (rest <= 0) {
        joined
    } else {
        joined + " " + if (rest == 1) {
            stringResource(R.string.currency_more_one, rest)
        } else {
            stringResource(R.string.currency_more_many, rest)
        }
    }
}

/** Locale-aware date formatter used by cards, drafts and detail rows. */
@Composable
fun rememberDateFormatter(pattern: String = "d MMM yyyy"): DateTimeFormatter {
    val configuration = LocalConfiguration.current
    val locale = ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT
    return remember(locale, pattern) { DateTimeFormatter.ofPattern(pattern, locale) }
}

val DateFmt: DateTimeFormatter
    @Composable get() = rememberDateFormatter()

@Composable
fun formatDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(DateFmt)

// ---------------------------------------------------------------------------
// Category color + status pills
// ---------------------------------------------------------------------------

/** Opaque category container/content pair derived from the Layer 1 category tokens. */
@Composable
fun categoryColorPair(category: RenewalCategory): Pair<Color, Color> {
    val colors = RenewalTheme.colors
    val seed = when (category) {
        RenewalCategory.SUBSCRIPTION -> colors.catSubscription
        RenewalCategory.TRIAL -> colors.catTrial
        RenewalCategory.WARRANTY -> colors.catWarranty
        RenewalCategory.INSURANCE -> colors.catInsurance
        RenewalCategory.OTHER -> colors.catOther
    }
    val base = if (colors.isDark) colors.surfaceContainer else colors.surface
    val container = blendArgb(base, seed, if (colors.isDark) 0.26f else 0.16f)
    val content = if (colors.isDark) {
        blendArgb(seed, ARGB_WHITE, 0.28f)
    } else {
        blendArgb(seed, ARGB_BLACK, 0.30f)
    }
    return container.toColor() to content.toColor()
}

@Composable
fun categoryColorPair(categoryKey: String): Pair<Color, Color> = categoryColorPair(
    runCatching { RenewalCategory.valueOf(categoryKey) }.getOrDefault(RenewalCategory.OTHER)
)

/** Urgency pill: overdue/soon uses error/tertiary containers, inactive uses a neutral one. */
@Composable
fun UrgencyPill(item: RenewalItem, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    if (!item.isActive) {
        StatusPill(
            text = stringResource(if (item.isCancelled) R.string.cancelled_label else R.string.paused_label),
            container = colors.surfaceContainerHigh,
            content = colors.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val container = when {
        days <= 2 -> colors.errorContainer
        days <= 7 -> colors.tertiaryContainer
        else -> colors.surfaceContainerHigh
    }
    val content = when {
        days <= 2 -> colors.onErrorContainer
        days <= 7 -> colors.onTertiaryContainer
        else -> colors.onSurfaceVariant
    }
    StatusPill(
        text = relativeLabel(days),
        container = container,
        content = content,
        modifier = modifier
    )
}

/** Small count capsule used beside section headings. */
@Composable
fun CountPill(count: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RenewalTheme.shapes.pillShape)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = Spacing.xs, vertical = 2.dp)
    ) {
        Text(
            text = count.toString(),
            style = RenewalTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
    }
}
