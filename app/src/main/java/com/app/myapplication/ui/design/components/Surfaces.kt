package com.app.myapplication.ui.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.app.myapplication.ui.design.effects.ShimmerBox
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeFamily
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor

/** Eyebrow + section heading with an optional trailing action. */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = AppTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.xs, bottom = Spacing.xxs),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (overline != null) {
                Text(
                    text = overline.uppercase(),
                    style = AppTheme.type.overline,
                    color = tokens.primary.toColor()
                )
                Spacer(Modifier.height(Spacing.xxs))
            }
            Text(
                text = title,
                style = AppTheme.type.headlineSmall,
                color = tokens.onSurface.toColor()
            )
        }
        if (actionLabel != null && onAction != null) {
            val interaction = remember { MutableInteractionSource() }
            Text(
                text = actionLabel,
                style = AppTheme.type.labelMedium,
                color = tokens.primary.toColor(),
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(interaction, ripple(bounded = false), role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
            )
        }
    }
}

/** Generic tappable row with leading icon tile, title/subtitle and trailing element. */
@Composable
fun AppListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconContainer: Color = AppTheme.tokens.primaryContainer.toColor(),
    iconContent: Color = AppTheme.tokens.onPrimaryContainer.toColor(),
    trailingText: String? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val tokens = AppTheme.tokens
    val interaction = remember { MutableInteractionSource() }
    var base = modifier.fillMaxWidth()
    if (onClick != null) {
        base = base
            .pressScale(interaction, enabled = enabled, pressedScale = 0.985f)
            .clip(AppTheme.shapes.smShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = tokens.primary.toColor()),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    }
    Row(
        modifier = base.padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            IconTile(icon = icon, container = iconContainer, content = iconContent, size = 40)
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AppTheme.type.titleMedium,
                color = if (enabled) tokens.onSurface.toColor() else tokens.muted.toColor(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor(),
                    modifier = Modifier.padding(top = Spacing.xxs)
                )
            }
        }
        if (trailingText != null) {
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = trailingText,
                style = AppTheme.type.labelMedium,
                color = tokens.primary.toColor(),
                maxLines = 1
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = tokens.muted.toColor(),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Small brand mark used on onboarding / auth / paywall. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Int = 48) {
    val shape = RoundedCornerShape(percent = 32)
    val tokens = AppTheme.tokens
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(tokens.heroStart.toColor(), tokens.heroEnd.toColor())
                ),
                shape
            )
            .border(1.dp, tokens.glassHighlight.toColor().copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Logo,
            contentDescription = null,
            tint = tokens.onHero.toColor(),
            modifier = Modifier.size((size * 0.62f).dp)
        )
    }
}

/** Illustrated empty state with glowing halo icon and optional actions. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    val tokens = AppTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            tokens.primaryContainer.toColor(),
                            tokens.primaryContainer.toColor().copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(tokens.surface.toColor().copy(alpha = 0.85f))
                    .border(1.dp, tokens.outlineSoft.toColor(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.primary.toColor(),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = AppTheme.type.headlineSmall,
            color = tokens.onSurface.toColor(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = AppTheme.type.bodyMedium,
            color = tokens.muted.toColor(),
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(22.dp))
            AppButton(
                label = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.Plus
            )
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(8.dp))
            AppButton(
                label = secondaryLabel,
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonStyle.TEXT
            )
        }
    }
}

/** Shimmering replacement card while data loads. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val shapes = AppTheme.shapes
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .background(AppTheme.tokens.surface.toColor())
            .border(1.dp, AppTheme.tokens.outlineSoft.toColor(), shapes.card)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShimmerBox(Modifier.size(46.dp), RoundedCornerShape(percent = 34))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                ShimmerBox(Modifier.fillMaxWidth(0.62f).height(16.dp))
                Spacer(Modifier.height(8.dp))
                ShimmerBox(Modifier.fillMaxWidth(0.4f).height(12.dp))
            }
            Spacer(Modifier.width(12.dp))
            ShimmerBox(Modifier.size(width = 56.dp, height = 18.dp))
        }
        Spacer(Modifier.height(16.dp))
        ShimmerBox(Modifier.fillMaxWidth(0.32f).height(14.dp))
    }
}

@Composable
fun SkeletonList(count: Int = 4, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        repeat(count) { SkeletonCard() }
    }
}

/** Styled confirmation / decision dialog. */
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
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    if (AppTheme.theme.family == AppThemeFamily.SYSTEM_GLASS) {
        IosAlert(
            title = title,
            body = body,
            confirmLabel = confirmLabel,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            dismissLabel = dismissLabel,
            destructive = destructive,
            extraContent = extraContent
        )
        return
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp)
                .clip(shapes.xlShape)
                .background(tokens.surface.toColor())
                .border(1.dp, tokens.outlineSoft.toColor(), shapes.xlShape)
                .padding(Spacing.xl)
        ) {
            if (icon != null) {
                IconTile(
                    icon = icon,
                    container = if (destructive) tokens.errorContainer.toColor() else tokens.primaryContainer.toColor(),
                    content = if (destructive) tokens.onErrorContainer.toColor() else tokens.onPrimaryContainer.toColor(),
                    size = 48
                )
                Spacer(Modifier.height(16.dp))
            }
            Text(
                text = title,
                style = AppTheme.type.headlineSmall,
                color = tokens.onSurface.toColor()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
            )
            if (extraContent != null) {
                Spacer(Modifier.height(Spacing.sm))
                extraContent()
            }
            Spacer(Modifier.height(Spacing.xl))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                if (dismissLabel != null) {
                    AppButton(
                        label = dismissLabel,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        style = AppButtonStyle.OUTLINE
                    )
                }
                AppButton(
                    label = confirmLabel,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    style = if (destructive) AppButtonStyle.DANGER else AppButtonStyle.PRIMARY
                )
            }
        }
    }
}

/** Tiny tracked uppercase overline label. */
@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = AppTheme.tokens.primary.toColor()) {
    Text(
        text = text.uppercase(),
        style = AppTheme.type.overline.copy(letterSpacing = 1.4.sp),
        color = color,
        modifier = modifier
    )
}


/**
 * Native-style alert for the SYSTEM_GLASS family: 270dp wide, 14dp radius, centred title
 * and message, hairline-separated stacked buttons with blue (or red destructive) labels.
 */
@Composable
private fun IosAlert(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String?,
    destructive: Boolean,
    extraContent: (@Composable ColumnScope.() -> Unit)?
) {
    val tokens = AppTheme.tokens
    val hairline = tokens.outlineSoft.toColor()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .width(270.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.surface.toColor())
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = AppTheme.type.headlineMedium,
                    color = tokens.onSurface.toColor(),
                    textAlign = TextAlign.Center
                )
                if (body.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = body,
                        style = AppTheme.type.bodySmall,
                        color = tokens.onSurface.toColor().copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
                if (extraContent != null) {
                    Spacer(Modifier.height(Spacing.sm))
                    extraContent()
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(hairline)
            )
            Row(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                if (dismissLabel != null) {
                    IosAlertButton(
                        label = dismissLabel,
                        onClick = onDismiss,
                        color = tokens.primary.toColor(),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .width(0.5.dp)
                            .fillMaxHeight()
                            .background(hairline)
                    )
                }
                IosAlertButton(
                    label = confirmLabel,
                    onClick = onConfirm,
                    color = if (destructive) tokens.error.toColor() else tokens.primary.toColor(),
                    modifier = Modifier.weight(1f),
                    emphasized = true
                )
            }
        }
    }
}

@Composable
private fun IosAlertButton(
    label: String,
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interaction, indication = ripple(bounded = false), onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = AppTheme.type.labelLarge.copy(
                fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

