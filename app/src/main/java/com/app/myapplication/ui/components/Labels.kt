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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.app.myapplication.ui.theme.StitchType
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
        RenewalCategory.ENTERTAINMENT -> R.string.cat_entertainment
        RenewalCategory.PRODUCTIVITY -> R.string.cat_productivity
        RenewalCategory.PRODUCTIVITY_AI -> R.string.cat_productivity_ai
        RenewalCategory.AI_ASSISTANT -> R.string.cat_ai_assistant
        RenewalCategory.CLOUD_STORAGE -> R.string.cat_cloud_storage
        RenewalCategory.UTILITIES -> R.string.cat_utilities
        RenewalCategory.SECURITY -> R.string.cat_security
        RenewalCategory.PHOTOGRAPHY -> R.string.cat_photography
        RenewalCategory.HEALTH -> R.string.cat_health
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

/** Compact locale-aware day + month label (e.g. `23 Dec`) for tight single-line cards. */
val ShortDateFmt: DateTimeFormatter
    @Composable get() = rememberDateFormatter("d MMM")

@Composable
fun formatShortDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(ShortDateFmt)

// ---------------------------------------------------------------------------
// Category color + status pills
// ---------------------------------------------------------------------------

/** Opaque category container/content pair derived from the Layer 1 category tokens. */
@Composable
fun categoryColorPair(category: RenewalCategory): Pair<Color, Color> {
    val colors = RenewalTheme.colors
    val (container, content) = when (category) {
        RenewalCategory.SUBSCRIPTION -> colors.cobaltPill to colors.cobaltInk
        RenewalCategory.TRIAL -> colors.emeraldPill to colors.emeraldInk
        RenewalCategory.WARRANTY -> colors.amberPill to colors.amberInk
        RenewalCategory.INSURANCE -> colors.violetPill to colors.onVioletPill
        RenewalCategory.OTHER -> colors.surfaceVariant to colors.onSurfaceVariant
        RenewalCategory.ENTERTAINMENT -> colors.cobaltPill to colors.cobaltInk
        RenewalCategory.PRODUCTIVITY -> colors.emeraldPill to colors.emeraldInk
        RenewalCategory.PRODUCTIVITY_AI -> colors.emeraldPill to colors.emeraldInk
        RenewalCategory.AI_ASSISTANT -> colors.violetPill to colors.onVioletPill
        RenewalCategory.CLOUD_STORAGE -> colors.amberPill to colors.amberInk
        RenewalCategory.UTILITIES -> colors.surfaceVariant to colors.onSurfaceVariant
        RenewalCategory.SECURITY -> colors.violetPill to colors.onVioletPill
        RenewalCategory.PHOTOGRAPHY -> colors.amberPill to colors.amberInk
        RenewalCategory.HEALTH -> colors.errorContainer to colors.onErrorContainer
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
    if (!item.isActive) {
        StatusPill(
            text = stringResource(if (item.isCancelled) R.string.cancelled_label else R.string.paused_label),
            container = Stitch.track,
            content = Stitch.slate,
            modifier = modifier
        )
        return
    }
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    when {
        days <= 2 -> StatusPill(
            text = relativeLabel(days),
            container = Stitch.crimsonSolid,
            content = Stitch.onCrimsonSolid,
            modifier = modifier
        )
        days <= 7 -> StatusPill(
            text = relativeLabel(days),
            container = Stitch.amberPill,
            content = Stitch.amberInk,
            modifier = modifier
        )
        else -> StatusPill(
            text = relativeLabel(days),
            container = Stitch.track,
            content = Stitch.slate,
            modifier = modifier
        )
    }
}

/** Small count capsule used beside section headings. */
@Composable
fun CountPill(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RenewalTheme.shapes.pillShape)
            .background(Stitch.track)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = count.toString(),
            style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp, tabular = true),
            color = Stitch.slate
        )
    }
}
