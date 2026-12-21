package com.app.myapplication.ui.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.os.ConfigurationCompat
import com.app.myapplication.R
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Design-system calendar dialog used by Add/Edit instead of the stock Material date picker.
 * It follows the app palette, week start day and locale, uses round day targets and keeps the
 * month header + actions inside the same surface as the rest of the app.
 */
@Composable
fun AppDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.getDefault()
    }
    val today = remember { LocalDate.now() }
    val initial = remember(initialEpochDay) { LocalDate.ofEpochDay(initialEpochDay) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(initial.toEpochDay()) }
    var visibleMonthEpochDay by rememberSaveable {
        mutableLongStateOf(YearMonth.from(initial).atDay(1).toEpochDay())
    }
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val month = YearMonth.from(LocalDate.ofEpochDay(visibleMonthEpochDay))
    val monthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMMM yyyy", locale) }
    val dayFormatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weekdayLabels = remember(firstDay, locale) {
        (0..6).map { offset ->
            firstDay.plus(offset.toLong()).getDisplayName(java.time.format.TextStyle.NARROW, locale)
        }
    }
    val gridStart = remember(month, firstDay) {
        val first = month.atDay(1)
        val offset = (first.dayOfWeek.value - firstDay.value + 7) % 7
        first.minusDays(offset.toLong())
    }
    val prevLabel = stringResource(R.string.calendar_prev_month)
    val nextLabel = stringResource(R.string.calendar_next_month)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 400.dp)
                .clip(shapes.xlShape)
                .background(tokens.surface.toColor())
                .border(1.dp, tokens.outlineSoft.toColor(), shapes.xlShape)
                .padding(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconButton(
                    icon = AppIcons.ChevronLeft,
                    contentDescription = prevLabel,
                    onClick = { visibleMonthEpochDay = month.minusMonths(1).atDay(1).toEpochDay() },
                    style = AppIconButtonStyle.GHOST
                )
                Text(
                    text = month.atDay(1).format(monthFormatter),
                    style = AppTheme.type.titleLarge,
                    color = tokens.onSurface.toColor(),
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1
                )
                AppIconButton(
                    icon = AppIcons.ChevronRight,
                    contentDescription = nextLabel,
                    onClick = { visibleMonthEpochDay = month.plusMonths(1).atDay(1).toEpochDay() },
                    style = AppIconButtonStyle.GHOST
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        style = AppTheme.type.labelSmall,
                        color = tokens.muted.toColor(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(Spacing.xxs))
            for (row in 0 until 6) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (column in 0 until 7) {
                        val date = gridStart.plusDays((row * 7 + column).toLong())
                        val inMonth = YearMonth.from(date) == month
                        val isSelected = date == selected
                        val isToday = date == today && inMonth
                        val description = date.format(dayFormatter)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> tokens.primary.toColor()
                                        isToday -> tokens.primaryContainer.toColor()
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    if (isToday && !isSelected) {
                                        Modifier.border(1.dp, tokens.primary.toColor(), CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(role = Role.Button) {
                                    selectedEpochDay = date.toEpochDay()
                                    if (!inMonth) {
                                        visibleMonthEpochDay = YearMonth.from(date).atDay(1).toEpochDay()
                                    }
                                }
                                .semantics { contentDescription = description },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = AppTheme.type.bodyMedium,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> tokens.onPrimary.toColor()
                                    isToday -> tokens.onPrimaryContainer.toColor()
                                    inMonth -> tokens.onSurface.toColor()
                                    else -> tokens.muted.toColor().copy(alpha = 0.55f)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(Spacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                AppButton(
                    label = stringResource(R.string.cancel_label),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    style = AppButtonStyle.OUTLINE
                )
                AppButton(
                    label = stringResource(R.string.ok_label),
                    onClick = { onConfirm(selected.toEpochDay()) },
                    modifier = Modifier.weight(1f),
                    style = AppButtonStyle.PRIMARY,
                    icon = AppIcons.Check
                )
            }
        }
    }
}
