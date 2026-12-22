package com.app.myapplication.ui.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor

enum class AppButtonStyle { PRIMARY, TONAL, OUTLINE, TEXT, DANGER }

/**
 * The single button component across the app, with five visual weights.
 * Primary uses the theme's accent gradient with a soft colored glow.
 */
@Composable
fun AppButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false
) {
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    val interaction = remember { MutableInteractionSource() }
    val shape = shapes.pill
    val height = if (compact) 40.dp else 52.dp
    val hPad = if (compact) 16.dp else 22.dp

    val primary = tokens.primary.toColor()
    val onPrimary = tokens.onPrimary.toColor()
    val gradientEnd = blendArgb(tokens.primary, tokens.secondary, 0.42f).toColor()
    val container: Color
    val content: Color
    var backgroundModifier: Modifier = Modifier
    var borderModifier: Modifier = Modifier

    when (style) {
        AppButtonStyle.PRIMARY -> {
            container = Color.Transparent
            content = onPrimary
            backgroundModifier = Modifier
                .shadow(
                    elevation = if (enabled) 10.dp else 0.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = primary,
                    spotColor = primary
                )
                .background(Brush.linearGradient(listOf(primary, gradientEnd)), shape)
        }
        AppButtonStyle.TONAL -> {
            container = tokens.primaryContainer.toColor()
            content = tokens.onPrimaryContainer.toColor()
            backgroundModifier = Modifier.background(container, shape)
        }
        AppButtonStyle.OUTLINE -> {
            container = tokens.surface.toColor().copy(alpha = 0.55f)
            content = tokens.onSurface.toColor()
            backgroundModifier = Modifier.background(container, shape)
            borderModifier = Modifier.border(1.2.dp, tokens.outline.toColor(), shape)
        }
        AppButtonStyle.TEXT -> {
            container = Color.Transparent
            content = tokens.primary.toColor()
        }
        AppButtonStyle.DANGER -> {
            container = tokens.errorContainer.toColor()
            content = tokens.onErrorContainer.toColor()
            backgroundModifier = Modifier.background(container, shape)
            borderModifier = Modifier.border(1.dp, tokens.error.toColor().copy(alpha = 0.35f), shape)
        }
    }

    val clickableModifier = Modifier
        .pressScale(interaction, enabled = enabled && !loading)
        .clip(shape)
        .then(backgroundModifier)
        .then(borderModifier)
        .clickable(
            interactionSource = interaction,
            indication = ripple(color = if (style == AppButtonStyle.PRIMARY) onPrimary else content),
            enabled = enabled && !loading,
            role = Role.Button,
            onClick = onClick
        )
        .defaultMinSize(minHeight = height)
        .height(height)
        .padding(horizontal = if (style == AppButtonStyle.TEXT) 12.dp else hPad)

    Row(
        modifier = modifier.alpha(if (enabled) 1f else 0.45f).then(clickableModifier),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = content,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        val labelStyle = if (compact) AppTheme.type.labelMedium else AppTheme.type.labelLarge
        Text(
            text = label,
            style = labelStyle,
            color = content,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 12.sp,
                maxFontSize = labelStyle.fontSize,
                stepSize = 0.5.sp
            )
        )
    }
}

enum class AppIconButtonStyle { SOFT, GHOST, PRIMARY, DANGER, TONAL }

/** Circular/square icon-only action button with consistent 44dp touch target. */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppIconButtonStyle = AppIconButtonStyle.SOFT,
    enabled: Boolean = true
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    val shape = CircleShape
    val bg: Color = when (style) {
        AppIconButtonStyle.SOFT -> tokens.surfaceHigh.toColor()
        AppIconButtonStyle.GHOST -> Color.Transparent
        AppIconButtonStyle.PRIMARY -> tokens.primary.toColor()
        AppIconButtonStyle.DANGER -> tokens.errorContainer.toColor()
        AppIconButtonStyle.TONAL -> tokens.primaryContainer.toColor()
    }
    val fg: Color = when (style) {
        AppIconButtonStyle.PRIMARY -> tokens.onPrimary.toColor()
        AppIconButtonStyle.DANGER -> tokens.onErrorContainer.toColor()
        AppIconButtonStyle.TONAL -> tokens.onPrimaryContainer.toColor()
        else -> tokens.onSurface.toColor()
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .pressScale(interaction, enabled = enabled)
            .clip(shape)
            .background(bg, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, color = fg),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(21.dp)
        )
    }
}

/** Small pill button used inside cards (e.g. Mark paid on agenda rows). */
@Composable
fun MiniActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: AppButtonStyle = AppButtonStyle.TONAL
) {
    AppButton(
        label = label,
        onClick = onClick,
        modifier = modifier,
        style = style,
        icon = icon,
        compact = true
    )
}

/** Rounded-square icon tile used as a category leading visual. */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = AppTheme.tokens.primaryContainer.toColor(),
    content: Color = AppTheme.tokens.onPrimaryContainer.toColor(),
    size: Int = 44
) {
    val shape = RoundedCornerShape(percent = 34)
    Box(
        modifier = modifier
            .size(size.dp)
            .background(container, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size((size * 0.46f).dp)
        )
    }
}
