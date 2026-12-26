package com.app.myapplication.ui.components

import androidx.compose.ui.draw.clip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.StitchType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Stock Material 3 alert dialog with token shape and button styles. */
@Composable
fun AppDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String? = null,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    StitchDialog(onDismiss = onDismiss, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (icon != null) {
                IconTile(
                    icon = icon,
                    container = if (destructive) Stitch.crimsonPill else Stitch.emeraldPill,
                    content = if (destructive) Stitch.crimsonInk else Stitch.emeraldInk
                )
            }
            Text(
                text = title,
                style = StitchType.display(17.sp, FontWeight.ExtraBold, lineHeight = 22.sp, tracking = (-0.2).sp),
                color = Stitch.ink
            )
        }
        Text(
            text = body,
            style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 19.sp),
            color = Stitch.slate
        )
        if (extraContent != null) {
            extraContent()
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dismissLabel != null) {
                AppButton(
                    label = dismissLabel,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    style = AppButtonStyle.CANVAS
                )
            }
            AppButton(
                label = confirmLabel,
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                style = if (destructive) AppButtonStyle.DANGER else AppButtonStyle.OBSIDIAN
            )
        }
    }
}

/**
 * Stock Material 3 modal bottom sheet with the 14dp top-only shape and explicit
 * navigation-bar + IME padding on the content (the sheet itself owns no insets).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    StitchSheet(onDismiss = onDismissRequest, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RenewalTheme.shapes.sheetShape)
                .navigationBarsPadding()
                .imePadding(),
            content = content
        )
    }
}

/** Token-styled dropdown menu. */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RenewalTheme.shapes.sheetShape,
        containerColor = Stitch.card,
        border = BorderStroke(Layout.hairline, Stitch.hairline),
        content = content
    )
}

@Composable
fun AppMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = StitchType.sans(13.sp, FontWeight.Medium),
                color = if (enabled) Stitch.ink else Stitch.slate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        onClick = onClick,
        modifier = modifier.heightIn(min = Layout.touchTarget),
        leadingIcon = leadingIcon?.let { { Icon(imageVector = it, contentDescription = null, tint = Stitch.slate) } },
        trailingIcon = trailingIcon?.let { { Icon(imageVector = it, contentDescription = null, tint = Stitch.emeraldInk) } },
        enabled = enabled
    )
}

/** Epoch day <-> Material date-picker UTC millis. Pure so it is unit-testable. */
fun epochDayToUtcMillis(epochDay: Long): Long =
    LocalDate.ofEpochDay(epochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun utcMillisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()

/** Stock Material 3 calendar dialog (keeps app week-start/locale from the platform). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialEpochDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = epochDayToUtcMillis(initialEpochDay))
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selected = state.selectedDateMillis
                    if (selected != null) onConfirm(utcMillisToEpochDay(selected)) else onDismiss()
                }
            ) {
                Text(text = stringResource(R.string.ok_label))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel_label))
            }
        },
        shape = RenewalTheme.shapes.shape
    ) {
        DatePicker(state = state)
    }
}

/** Time picker state helper so call sites never build their own defaults. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppTimePickerState(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean
): TimePickerState = rememberTimePickerState(
    initialHour = initialHour,
    initialMinute = initialMinute,
    is24Hour = is24Hour
)

/** Dial-style Material 3 time picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTimePicker(state: TimePickerState, modifier: Modifier = Modifier) {
    TimePicker(state = state, modifier = modifier)
}

/** Keyboard-entry Material 3 time input (used inside dialogs and sheets). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTimeInput(state: TimePickerState, modifier: Modifier = Modifier) {
    TimeInput(state = state, modifier = modifier)
}
