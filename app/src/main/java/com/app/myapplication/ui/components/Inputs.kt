package com.app.myapplication.ui.components

import androidx.compose.ui.unit.sp

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.draw.clip

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.clickable

import androidx.compose.foundation.background

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType
import com.app.myapplication.ui.theme.Spacing

/** Token-styled text field: Material 3 colors, 10dp shape, no fixed height. */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    prefix: String? = null
) {
    StitchTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        supportingText = supportingText,
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        prefix = prefix
    )
}

/** Search field with a clear affordance that keeps a 48dp target. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    clearDescription: String? = null
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        label = placeholder,
        modifier = modifier,
        leadingIcon = AppIcons.Search,
        trailingIcon = if (value.isNotEmpty() && clearDescription != null) {
            {
                AppIconButton(
                    icon = AppIcons.Close,
                    contentDescription = clearDescription,
                    onClick = { onValueChange("") },
                    style = AppIconButtonStyle.GHOST
                )
            }
        } else {
            null
        }
    )
}

/** Material 3 switch with semantic toggle haptics. */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptics = RenewalTheme.haptics
    Box(
        modifier = modifier.heightIn(min = Layout.touchTarget),
        contentAlignment = Alignment.Center
    ) {
        StitchSwitch(
            checked = checked,
            onCheckedChange = {
                haptics.toggle(it)
                onCheckedChange(it)
            },
            enabled = enabled
        )
    }
}

/** Title/subtitle row with a trailing switch; the whole row stays >=56dp tall. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    titleMaxLines: Int = Int.MAX_VALUE,
    subtitleMaxLines: Int = 4,
    horizontalPadding: Dp = 16.dp
) {
    ListRow(
        title = title,
        subtitle = subtitle,
        leadingIcon = icon,
        minHeight = Layout.primaryControl,
        modifier = modifier,
        titleMaxLines = titleMaxLines,
        subtitleMaxLines = subtitleMaxLines,
        horizontalPadding = horizontalPadding,
        trailingContent = {
            AppSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        }
    )
}

@Composable
fun AppCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.heightIn(min = Layout.touchTarget),
        enabled = enabled
    )
}

@Composable
fun AppRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    RadioButton(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = Layout.touchTarget),
        enabled = enabled
    )
}

@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps
    )
}

/** Single-choice Material 3 segmented row with the shared 10dp shape. */
@Composable
fun AppSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val haptics = RenewalTheme.haptics
    val selected = selectedIndex.coerceIn(0, options.lastIndex)
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = 4.dp)
                .clip(CircleShape)
                .background(Stitch.track)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, label ->
                val active = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Layout.touchTarget)
                        .clickable {
                            haptics.perform(HapticSemantic.Selection)
                            onSelect(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp)
                            .clip(CircleShape)
                            .then(if (active) Modifier.background(Stitch.card) else Modifier)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = StitchType.sans(
                                size = 12.5.sp,
                                weight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                lineHeight = 16.sp
                            ),
                            color = if (active) Stitch.ink else Stitch.slate,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

/** Simple inline label + control row used by settings-style forms. */
@Composable
fun SelectionRow(
    label: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Layout.touchTarget),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

/**
 * Two-line dropdown trigger plus Material menu for filter bars. The value wraps
 * (never ellipsizes) and the tile grows with font scale.
 */
@Composable
fun AppDropdownField(
    label: String,
    value: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    StitchSelectTile(
        label = label,
        value = value,
        onClick = { expanded = true },
        modifier = modifier.heightIn(min = Layout.touchTarget),
        enabled = enabled
    )
    AppMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        options.forEachIndexed { index, option ->
            AppMenuItem(
                text = option,
                onClick = {
                    expanded = false
                    onSelect(index)
                },
                trailingIcon = if (index == safeIndex) AppIcons.Check else null
            )
        }
    }
}

/** Material 3 filter chip with a 48dp minimum target. */
@Composable
fun AppFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    StitchPillChip(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = Layout.touchTarget),
        leadingIcon = leadingIcon
    )
}

/** Read-only picker trigger styled like a text field (opens a date/time/currency surface). */
@Composable
fun AppPickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    StitchSelectTile(
        label = label,
        value = value,
        onClick = onClick,
        modifier = modifier.heightIn(min = Layout.touchTarget),
        leadingIcon = leadingIcon
    )
}

/**
 * Multi-select reminder lead-day picker: preset chips plus any legacy custom value.
 * Keeps at least one lead selected.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiLeadDaysPicker(
    selected: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = (listOf(0, 1, 2, 3, 5, 7, 14, 30) + selected.filter { it in 0..30 }).distinct().sorted()
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        presets.forEach { days ->
            val isSelected = days in selected
            AppFilterChip(
                label = if (days == 0) {
                    stringResource(R.string.lead_on_day)
                } else {
                    pluralStringResource(R.plurals.days_count, days, days)
                },
                selected = isSelected,
                onClick = {
                    val next = if (isSelected) selected - days else selected + days
                    if (next.isNotEmpty()) onSelectionChange(next)
                }
            )
        }
    }
}

/** Two-state tile matching [AppDropdownField] (e.g. Agenda view toggle). */
@Composable
fun AppToggleTile(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    StitchSelectTile(
        label = label,
        value = value,
        onClick = onClick,
        modifier = modifier.heightIn(min = Layout.touchTarget),
        leadingIcon = leadingIcon,
        trailingIcon = if (selected) Ms.Check else null,
        container = if (selected) Stitch.emeraldPill else Stitch.canvas
    )
}
