package com.app.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.theme.StitchType

/** Stitch track-pill segmented control with emerald/slate labels and Manrope active text. */
@Composable
fun StitchSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onSelectHaptic: (() -> Unit)? = null
) {
    if (options.isEmpty()) return
    val selected = selectedIndex.coerceIn(0, options.lastIndex)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Stitch.track)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(CircleShape)
                    .then(if (active) Modifier.background(Stitch.card) else Modifier)
                    .clickable {
                        onSelectHaptic?.invoke()
                        onSelect(index)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = StitchType.sans(
                        size = 12.sp,
                        weight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        lineHeight = 16.sp
                    ),
                    color = if (active) Stitch.ink else Stitch.slate,
                    maxLines = 1
                )
            }
        }
    }
}

/** Stitch filter/triage pill: obsidian when selected, card with hairline ring otherwise. */
@Composable
fun StitchPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    dot: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) Stitch.ink else Stitch.card)
            .then(if (selected) Modifier else Modifier.border(1.dp, Stitch.hairline, CircleShape))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (dot != null) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
        }
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) Stitch.card else Stitch.slate,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            style = StitchType.sans(12.sp, if (selected) FontWeight.SemiBold else FontWeight.Medium, lineHeight = 16.sp),
            color = if (selected) Stitch.card else Stitch.ink,
            maxLines = 1
        )
    }
}

/** Stitch filled input: canvas fill, 12dp corners, optional stacked label. */
@Composable
fun StitchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    prefix: String? = null
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = StitchType.sans(12.sp, FontWeight.Medium, lineHeight = 16.sp),
            color = if (isError) Stitch.crimsonInk else Stitch.slate
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .background(Stitch.canvas)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Stitch.slate,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (prefix != null) {
                Text(
                    text = prefix,
                    style = StitchType.sans(14.sp, FontWeight.SemiBold),
                    color = Stitch.slate
                )
            }
            StitchBasicField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = placeholder,
                style = StitchType.sans(14.sp, FontWeight.Medium, lineHeight = 20.sp),
                singleLine = singleLine,
                enabled = enabled,
                keyboardOptions = keyboardOptions,
                visualTransformation = visualTransformation
            )
            if (trailingIcon != null) trailingIcon()
        }
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = StitchType.sans(11.5.sp, FontWeight.Medium),
                color = if (isError) Stitch.crimsonInk else Stitch.slate,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/** Base row used by the Stitch dropdown/select triggers. */
@Composable
fun StitchSelectTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    enabled: Boolean = true,
    container: androidx.compose.ui.graphics.Color = Stitch.canvas
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .background(container)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = Stitch.slate, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label.uppercase(),
                style = StitchType.sans(10.sp, FontWeight.SemiBold, lineHeight = 13.sp, tracking = 0.4.sp),
                color = Stitch.slate,
                maxLines = 2
            )
            Text(
                text = value,
                style = StitchType.sans(13.sp, FontWeight.Medium, lineHeight = 17.sp, tabular = true),
                color = Stitch.ink,
                maxLines = 3
            )
        }
        Icon(
            imageVector = trailingIcon ?: Ms.ExpandMore,
            contentDescription = null,
            tint = Stitch.slate,
            modifier = Modifier.size(18.dp)
        )
    }
}


