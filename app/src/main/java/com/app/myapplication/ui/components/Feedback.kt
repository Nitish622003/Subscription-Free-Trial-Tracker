package com.app.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.R
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.StitchType
import com.app.myapplication.ui.theme.toColor

/** Stitch snackbar: obsidian pill surface, white text, emerald action label. */
@Composable
fun AppSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val actionLabel = data.visuals.actionLabel
    Snackbar(
        modifier = modifier.widthIn(max = 560.dp),
        shape = RenewalTheme.shapes.shape,
        containerColor = Stitch.obsidian,
        contentColor = Stitch.onObsidian,
        actionContentColor = Stitch.emeraldPill,
        dismissActionContentColor = Stitch.onObsidian,
        action = actionLabel?.let { label ->
            {
                TextButton(
                    onClick = { data.performAction() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Stitch.emeraldPill)
                ) {
                    Text(text = label, style = StitchType.sans(13.sp, FontWeight.SemiBold))
                }
            }
        },
        dismissAction = if (data.visuals.withDismissAction) {
            {
                IconButton(onClick = { data.dismiss() }) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.dismiss_action),
                        tint = Stitch.onObsidian
                    )
                }
            }
        } else {
            null
        }
    ) {
        Text(
            text = data.visuals.message,
            style = StitchType.sans(13.sp, FontWeight.Medium),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Inline callout banner (permissions, limits, hints) with an optional action. */
@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = AppIcons.Info,
    container: Color = Stitch.canvas,
    content: Color = Stitch.slate,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    stackActionBelow: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RenewalTheme.shapes.shape)
            .background(container)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = if (stackActionBelow) Alignment.Top else Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier
                .padding(top = if (stackActionBelow) 2.dp else 0.dp)
                .size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                style = StitchType.sans(12.sp, FontWeight.Medium, lineHeight = 16.sp),
                color = content
            )
            if (stackActionBelow && actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    colors = ButtonDefaults.textButtonColors(contentColor = Stitch.emeraldInk),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = StitchType.sans(12.sp, FontWeight.SemiBold),
                        maxLines = 1
                    )
                }
            }
        }
        if (!stackActionBelow && actionLabel != null && onAction != null) {
            Spacer(Modifier.width(6.dp))
            TextButton(
                onClick = onAction,
                colors = ButtonDefaults.textButtonColors(contentColor = Stitch.emeraldInk),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = StitchType.sans(12.sp, FontWeight.SemiBold),
                    maxLines = 1
                )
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
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
            style = StitchType.sans(11.sp, FontWeight.SemiBold, lineHeight = 14.sp),
            color = content,
            maxLines = 1
        )
    }
}

/** Category pill with the Stitch category pill colors and icon. */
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
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = StitchType.display(15.5.sp, FontWeight.SemiBold, lineHeight = 20.sp, tracking = (-0.15).sp),
                color = Stitch.ink
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = StitchType.sans(12.sp, FontWeight.SemiBold),
                    color = Stitch.emeraldInk
                )
            }
        }
    }
}

/** Tracked uppercase overline label. */
@Composable
fun Overline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Stitch.slate
) {
    Text(
        text = text.uppercase(),
        style = StitchType.sans(10.sp, FontWeight.SemiBold, lineHeight = 13.sp, tracking = 0.8.sp),
        color = color,
        modifier = modifier
    )
}

/** App mark: obsidian tile with the emerald logo glyph. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, size: Int = 48) {
    val shape = RenewalTheme.shapes.shape
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(Stitch.heroStart, Stitch.obsidianCore)),
                shape
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.Logo,
            contentDescription = null,
            tint = Stitch.emerald,
            modifier = Modifier.size((size * 0.58f).dp)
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconMonogram(
            icon = icon,
            size = 56.dp,
            container = Stitch.card,
            content = Stitch.slate,
            iconSize = 26.dp
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = title,
            style = StitchType.display(17.5.sp, FontWeight.SemiBold, lineHeight = 22.sp, tracking = (-0.2).sp),
            color = Stitch.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = StitchType.sans(13.sp, FontWeight.Normal, lineHeight = 18.sp),
            color = Stitch.slate,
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
    Box(modifier.background(Stitch.track, shape))
}

/** Placeholder card shown while Room's first emission is in flight. */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkeletonBlock(Modifier.size(40.dp))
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
