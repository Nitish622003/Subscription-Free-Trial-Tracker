package com.app.myapplication.ui.design.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeFamily
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor

@Composable
private fun appFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AppTheme.tokens.onSurface.toColor(),
    unfocusedTextColor = AppTheme.tokens.onSurface.toColor(),
    errorTextColor = AppTheme.tokens.onSurface.toColor(),
    disabledTextColor = AppTheme.tokens.muted.toColor(),
    focusedContainerColor = AppTheme.tokens.surface.toColor().copy(alpha = 0.92f),
    unfocusedContainerColor = AppTheme.tokens.surfaceHigh.toColor().copy(alpha = 0.86f),
    errorContainerColor = AppTheme.tokens.errorContainer.toColor(),
    focusedBorderColor = AppTheme.tokens.primary.toColor(),
    unfocusedBorderColor = AppTheme.tokens.outline.toColor().copy(alpha = 0.75f),
    errorBorderColor = AppTheme.tokens.error.toColor(),
    focusedLabelColor = AppTheme.tokens.primary.toColor(),
    unfocusedLabelColor = AppTheme.tokens.muted.toColor(),
    errorLabelColor = AppTheme.tokens.error.toColor(),
    focusedLeadingIconColor = AppTheme.tokens.primary.toColor(),
    unfocusedLeadingIconColor = AppTheme.tokens.muted.toColor(),
    focusedTrailingIconColor = AppTheme.tokens.onSurface.toColor(),
    unfocusedTrailingIconColor = AppTheme.tokens.muted.toColor(),
    focusedPlaceholderColor = AppTheme.tokens.muted.toColor(),
    unfocusedPlaceholderColor = AppTheme.tokens.muted.toColor(),
    cursorColor = AppTheme.tokens.primary.toColor(),
    errorCursorColor = AppTheme.tokens.error.toColor(),
    focusedSupportingTextColor = AppTheme.tokens.primary.toColor(),
    unfocusedSupportingTextColor = AppTheme.tokens.muted.toColor(),
    errorSupportingTextColor = AppTheme.tokens.error.toColor()
)

/** Text field styled to the token system: rounded, glassy, with accent focus. */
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
    val tokens = AppTheme.tokens
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        readOnly = false,
        textStyle = AppTheme.type.bodyLarge,
        label = { Text(label, style = AppTheme.type.labelMedium) },
        placeholder = placeholder?.let {
            { Text(it, style = AppTheme.type.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingIcon = trailingIcon,
        prefix = prefix?.let {
            { Text(it, style = AppTheme.type.titleMedium, color = tokens.muted.toColor()) }
        },
        supportingText = supportingText?.let {
            { Text(it, style = AppTheme.type.bodySmall) }
        },
        isError = isError,
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = AppTheme.shapes.control,
        colors = appFieldColors()
    )
}

/** Search field with clear affordance. */
@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    clearDescription: String? = null
) {
    val tokens = AppTheme.tokens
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
                    style = AppIconButtonStyle.GHOST,
                    modifier = Modifier.size(36.dp)
                )
            }
        } else null
    )
}

/** Segmented control with a spring-animated selection thumb. */
@Composable
fun AppSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val tokens = AppTheme.tokens
    val pill = RoundedCornerShape(percent = 50)
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)
    val interaction = remember { MutableInteractionSource() }
    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .clip(pill)
            .background(tokens.surfaceHigh.toColor().copy(alpha = 0.85f))
            .padding(4.dp)
    ) {
        val count = options.size
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeSelected,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "segmentOffset"
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(pill)
                .background(tokens.primary.toColor())
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val selected = index == safeSelected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .clickable(
                            interactionSource = if (selected) null else interaction,
                            indication = ripple(bounded = false, color = tokens.primary.toColor()),
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = AppTheme.type.labelMedium,
                        color = if (selected) tokens.onPrimary.toColor() else tokens.onSurface.toColor(),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

/** Accent-switch in theme colors. */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    if (AppTheme.theme.family == AppThemeFamily.SYSTEM_GLASS) {
        IosSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
        return
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = tokens.onPrimary.toColor(),
            checkedTrackColor = tokens.primary.toColor(),
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = tokens.muted.toColor(),
            uncheckedTrackColor = tokens.surfaceHigh.toColor(),
            uncheckedBorderColor = tokens.outline.toColor(),
            disabledCheckedTrackColor = tokens.primary.toColor().copy(alpha = 0.4f),
            disabledUncheckedTrackColor = tokens.surfaceHigh.toColor().copy(alpha = 0.5f)
        )
    )
}

/** Slider styled with the token palette. */
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = tokens.primary.toColor(),
            activeTrackColor = tokens.primary.toColor(),
            inactiveTrackColor = tokens.surfaceHigh.toColor(),
            activeTickColor = tokens.onPrimary.toColor().copy(alpha = 0.7f),
            inactiveTickColor = tokens.outline.toColor(),
            disabledThumbColor = tokens.muted.toColor(),
            disabledActiveTrackColor = tokens.muted.toColor(),
            disabledInactiveTrackColor = tokens.surfaceHigh.toColor()
        )
    )
}

/** Row with title/subtitle on the left and a switch on the right. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            IconTile(icon = icon, size = 40)
            Spacer(Modifier.width(Spacing.sm))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = AppTheme.type.titleSmall, color = tokens.onSurface.toColor())
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    subtitle,
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
                )
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        AppSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/** Small inline banner (permission warnings, free limit, budget hints). */
@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Info,
    container: Color = AppTheme.tokens.primaryContainer.toColor(),
    content: Color = AppTheme.tokens.onPrimaryContainer.toColor(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = AppTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.mdShape)
            .background(container)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            text = text,
            style = AppTheme.type.bodySmall,
            color = content,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(Spacing.xs))
            val interaction = remember { MutableInteractionSource() }
            Text(
                text = actionLabel,
                style = AppTheme.type.labelMedium,
                color = tokens.primary.toColor(),
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(interaction, ripple(bounded = false), onClick = onAction)
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
            )
        }
    }
}


// ---------------------------------------------------------------------------
// Dropdowns, selection tiles and preset pickers
// ---------------------------------------------------------------------------

/**
 * Styled dropdown trigger + menu used by compact filter bars. Keeps the current
 * value visible on the trigger so the filter state never hides behind an icon.
 */
@Composable
fun AppDropdown(
    label: String,
    value: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        SelectTile(
            label = label,
            value = value,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            trailingIcon = AppIcons.ChevronDown,
            onClick = { expanded = true }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = tokens.surface.toColor(),
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            shape = AppTheme.shapes.mdShape,
            border = BorderStroke(1.dp, tokens.outlineSoft.toColor())
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = AppTheme.type.bodyMedium,
                            color = if (selected) tokens.primary.toColor() else tokens.onSurface.toColor()
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = tokens.primary.toColor(),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    colors = MenuDefaults.itemColors(
                        textColor = tokens.onSurface.toColor(),
                        trailingIconColor = tokens.primary.toColor()
                    )
                )
            }
        }
    }
}

/** Two-state tile matching the dropdown trigger (e.g. Agenda view toggle). */
@Composable
fun AppToggleTile(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    SelectTile(
        label = label,
        value = value,
        modifier = modifier,
        selected = selected,
        leadingIcon = leadingIcon,
        trailingIcon = if (selected) AppIcons.Check else null,
        role = Role.Checkbox,
        onClick = onClick
    )
}

@Composable
private fun SelectTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    role: Role = Role.DropdownList
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val shape = AppTheme.shapes.mdShape
    val container = if (selected) tokens.primaryContainer.toColor() else tokens.surface.toColor().copy(alpha = 0.90f)
    val labelColor = if (selected) tokens.onPrimaryContainer.toColor() else tokens.muted.toColor()
    val valueColor = if (selected) tokens.onPrimaryContainer.toColor() else tokens.onSurface.toColor()
    val iconTint = if (selected) tokens.onPrimaryContainer.toColor() else tokens.muted.toColor()
    val borderColor = if (selected) tokens.primary.toColor() else tokens.outlineSoft.toColor()
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .pressScale(interaction, enabled = enabled, pressedScale = 0.97f)
            .clip(shape)
            .background(container)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tokens.primary.toColor()),
                enabled = enabled,
                role = role,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label.uppercase(),
                style = AppTheme.type.overline,
                color = labelColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = AppTheme.type.titleSmall,
                color = valueColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Reminder lead-time picker: a row of plain-language presets (on the day, 1, 2, 3,
 * 5, 7, 14, 30 days) instead of a fiddly 0–30 slider. A custom existing value is
 * kept as an extra chip so legacy data stays selectable.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeadDaysPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = (listOf(0, 1, 2, 3, 5, 7, 14, 30) + value.coerceIn(0, 30)).distinct().sorted()
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        presets.forEach { days ->
            AppChip(
                label = if (days == 0) {
                    stringResource(R.string.lead_on_day)
                } else {
                    pluralStringResource(R.plurals.days_count, days, days)
                },
                selected = days == value,
                onClick = { onValueChange(days) },
                leadingIcon = if (days == value) AppIcons.Check else null
            )
        }
    }
}


/**
 * Multi-select reminder lead-day picker used for multiple reminders per item. Keeps at
 * least one lead selected and preserves any legacy custom value as an extra chip.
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
            AppChip(
                label = if (days == 0) {
                    stringResource(R.string.lead_on_day)
                } else {
                    pluralStringResource(R.plurals.days_count, days, days)
                },
                selected = isSelected,
                onClick = {
                    val next = if (isSelected) selected - days else selected + days
                    if (next.isNotEmpty()) onSelectionChange(next)
                },
                leadingIcon = if (isSelected) AppIcons.Check else null
            )
        }
    }
}

/** iOS-style switch used by the SYSTEM_GLASS family: 51x31 pill, white thumb, system green. */
private val IosSwitchGreen = Color(0xFF34C759)
private val IosSwitchOffLight = Color(0xFFE9E9EA)
private val IosSwitchOffDark = Color(0xFF39393D)

@Composable
private fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    val track by androidx.compose.animation.animateColorAsState(
        targetValue = when {
            checked -> IosSwitchGreen
            tokens.isDark -> IosSwitchOffDark
            else -> IosSwitchOffLight
        },
        label = "iosSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "iosSwitchThumb"
    )
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(track)
            .then(
                if (enabled) {
                    Modifier.clickable(role = Role.Switch) { onCheckedChange(!checked) }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(27.dp)
                .shadow(elevation = 1.dp, shape = androidx.compose.foundation.shape.CircleShape)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color.White)
        )
    }
}

