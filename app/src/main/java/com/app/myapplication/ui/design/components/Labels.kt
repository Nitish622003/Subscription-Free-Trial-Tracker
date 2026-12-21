package com.app.myapplication.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.icons.categoryIcon
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ---------------------------------------------------------------------------
// Shared localized labels (locale-aware, no hardcoded English)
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
fun daysLabel(days: Int): String = pluralStringResource(R.plurals.days_count, days, days)

@Composable
fun itemsLabel(count: Int): String = pluralStringResource(R.plurals.items_count, count, count)

@Composable
fun chargesLabel(count: Int): String = pluralStringResource(R.plurals.charges_count, count, count)

/** Compact per-currency totals: biggest two entries, then "and N more". */
@Composable
fun compactCurrencyTotals(totals: Map<String, Long>, maxShown: Int = 2): String {
    if (totals.isEmpty()) return ""
    val sorted = totals.entries.sortedByDescending { it.value }
    val shown = sorted.take(maxShown).joinToString(" · ") { (currency, minor) ->
        MoneyUtils.format(minor, currency)
    }
    val rest = sorted.size - maxShown
    return if (rest <= 0) {
        shown
    } else {
        shown + " " + if (rest == 1) {
            stringResource(R.string.currency_more_one, rest)
        } else {
            stringResource(R.string.currency_more_many, rest)
        }
    }
}

@Composable
fun rememberDateFormatter(pattern: String = "d MMM yyyy"): DateTimeFormatter {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val locale = androidx.core.os.ConfigurationCompat.getLocales(configuration).get(0)
        ?: java.util.Locale.ROOT
    return remember(locale, pattern) { DateTimeFormatter.ofPattern(pattern, locale) }
}

val DateFmt: DateTimeFormatter
    @Composable get() = rememberDateFormatter()

@Composable
fun formatDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateFmt)

@Composable
fun categoryColorPair(categoryKey: String): Pair<Color, Color> {
    val tokens = AppTheme.tokens
    val seed = tokens.categoryColor(categoryKey)
    val container = blendArgb(tokens.surface, seed, if (tokens.isDark) 0.26f else 0.16f)
    val content = if (tokens.isDark) {
        blendArgb(seed, 0xFFFFFFFF, 0.28f)
    } else {
        blendArgb(seed, 0xFF000000, 0.30f)
    }
    return container.toColor() to content.toColor()
}

@Composable
fun categoryColorPair(category: RenewalCategory): Pair<Color, Color> =
    categoryColorPair(category.name)

// ---------------------------------------------------------------------------
// Chips & pills
// ---------------------------------------------------------------------------

/** Static status pill (e.g. "Due in 3 days", "Paused"). */
@Composable
fun StatusPill(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .background(container, RoundedCornerShape(percent = 50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = AppTheme.type.labelSmall.copy(letterSpacing = 0.2.sp),
            color = content,
            maxLines = 1
        )
    }
}

@Composable
fun CategoryBadge(category: RenewalCategory, modifier: Modifier = Modifier) {
    val (container, content) = categoryColorPair(category)
    StatusPill(
        text = categoryLabel(category),
        container = container,
        content = content,
        modifier = modifier,
        icon = categoryIcon(category)
    )
}

@Composable
fun CategoryBadge(categoryKey: String, modifier: Modifier = Modifier) {
    val category = runCatching { RenewalCategory.valueOf(categoryKey) }.getOrDefault(RenewalCategory.OTHER)
    CategoryBadge(category, modifier)
}

/** Selectable filter chip with animated active state. */
@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) tokens.primary.toColor() else tokens.surface.toColor().copy(alpha = 0.88f),
        animationSpec = tween(180),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) tokens.onPrimary.toColor() else tokens.onSurface.toColor(),
        animationSpec = tween(180),
        label = "chipFg"
    )
    val borderColor = if (selected) Color.Transparent else tokens.outline.toColor().copy(alpha = 0.7f)
    Row(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(RoundedCornerShape(percent = 50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(percent = 50))
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = fg),
                role = Role.Checkbox,
                onClick = onClick
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = AppTheme.type.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Compact accent-colored label pill (used for trial guard, badges, etc.). */
@Composable
fun AccentPill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = AppTheme.tokens.primaryContainer.toColor(),
    content: Color = AppTheme.tokens.onPrimaryContainer.toColor(),
    icon: ImageVector? = null
) {
    StatusPill(text = text, container = container, content = content, modifier = modifier, icon = icon)
}

/**
 * Computes the urgency pill for an item: overdue/today/soon uses error/tertiary containers,
 * inactive items show paused/cancelled, otherwise neutral.
 */
@Composable
fun UrgencyPill(item: RenewalItem, modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    if (!item.isActive) {
        StatusPill(
            text = stringResource(if (item.isCancelled) R.string.cancelled_label else R.string.paused_label),
            container = tokens.surfaceHigh.toColor(),
            content = tokens.muted.toColor(),
            modifier = modifier
        )
        return
    }
    val container: Color
    val content: Color
    when {
        days <= 2 -> {
            container = tokens.errorContainer.toColor()
            content = tokens.onErrorContainer.toColor()
        }
        days <= 7 -> {
            container = tokens.tertiaryContainer.toColor()
            content = tokens.onTertiaryContainer.toColor()
        }
        else -> {
            container = tokens.surfaceHigh.toColor()
            content = tokens.muted.toColor()
        }
    }
    StatusPill(
        text = relativeLabel(days),
        container = container,
        content = content,
        modifier = modifier
    )
}
