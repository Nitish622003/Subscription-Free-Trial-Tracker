package com.app.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor

/** Material 3 snackbar used by the shell host for messages and undo prompts. */
@Composable
fun AppSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val actionLabel = data.visuals.actionLabel
    Snackbar(
        modifier = modifier.widthIn(max = 560.dp),
        shape = RenewalTheme.shapes.shape,
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        actionContentColor = MaterialTheme.colorScheme.inversePrimary,
        dismissActionContentColor = MaterialTheme.colorScheme.inverseOnSurface,
        action = actionLabel?.let { label ->
            {
                TextButton(
                    onClick = { data.performAction() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.inversePrimary
                    )
                ) {
                    Text(text = label)
                }
            }
        },
        dismissAction = if (data.visuals.withDismissAction) {
            {
                IconButton(onClick = { data.dismiss() }) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.dismiss_action)
                    )
                }
            }
        } else {
            null
        }
    ) {
        Text(text = data.visuals.message, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** Inline callout banner (permissions, limits, hints) with an optional action. */
@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Info,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RenewalTheme.shapes.shape)
            .background(container)
            .padding(DenseCardPadding),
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
            style = RenewalTheme.typography.bodySmall,
            color = content,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(Spacing.xs))
            TextButton(
                onClick = onAction,
                colors = ButtonDefaults.textButtonColors(contentColor = content)
            ) {
                Text(text = actionLabel, maxLines = 1)
            }
        }
    }
}

/** Static status pill: container/content pair supplied from semantic roles. */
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
            .clip(RenewalTheme.shapes.pillShape)
            .background(container)
            .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = RenewalTheme.typography.labelSmall,
            color = content,
            maxLines = 1
        )
    }
}

/** Category pill with the Layer 1 category colors and icon. */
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
    CategoryBadge(
        category = runCatching { RenewalCategory.valueOf(categoryKey) }.getOrDefault(RenewalCategory.OTHER),
        modifier = modifier
    )
}

/** Eyebrow + section heading with an optional trailing action. */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.xs, bottom = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (overline != null) {
                Overline(text = overline)
                Spacer(Modifier.height(Spacing.xxs))
            }
            Text(
                text = title,
                style = RenewalTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionLabel, style = RenewalTheme.typography.labelMedium)
            }
        }
    }
}

/** Tracked uppercase overline label. */
@Composable
fun Overline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Text(
        text = text.uppercase(),
        style = RenewalTheme.typography.overline,
        color = color,
        modifier = modifier
    )
}

/** App mark: hero gradient square with the logo glyph. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Int = 48) {
    val colors = RenewalTheme.colors
    val shape = RenewalTheme.shapes.shape
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(colors.heroStart.toColor(), colors.heroEnd.toColor())),
                shape
            )
            .border(1.dp, colors.glassHighlight.toColor().copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Logo,
            contentDescription = null,
            tint = colors.onHero.toColor(),
            modifier = Modifier.size((size * 0.62f).dp)
        )
    }
}

/** Empty state with a soft halo, primary icon and up to two actions. */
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
    val colors = MaterialTheme.colorScheme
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
                            colors.primaryContainer,
                            colors.primaryContainer.copy(alpha = 0.4f),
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
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = title,
            style = RenewalTheme.typography.headlineSmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = body,
            style = RenewalTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.lg))
            AppButton(
                label = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.Plus
            )
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(Spacing.xs))
            AppButton(
                label = secondaryLabel,
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonStyle.TEXT
            )
        }
    }
}

/** Static tonal skeleton block used by loading placeholders. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: Shape = RenewalTheme.shapes.shape) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape))
}

/** Placeholder card shown while Room's first emission is in flight. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(44.dp))
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                SkeletonBlock(Modifier.fillMaxWidth(0.62f).height(14.dp))
                Spacer(Modifier.height(Spacing.xs))
                SkeletonBlock(Modifier.fillMaxWidth(0.4f).height(12.dp))
            }
        }
    }
}

@Composable
fun SkeletonList(count: Int = 3, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        repeat(count) { SkeletonCard() }
    }
}
