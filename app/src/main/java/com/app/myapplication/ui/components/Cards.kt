package com.app.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.myapplication.ui.theme.CardContentPadding
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.toColor

/**
 * Standard content card: opaque tonal surface, 10dp shape, hairline outline and the
 * uniform 20x18 content inset. Floating chrome is the only treatment that uses glass.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    contentPadding: PaddingValues = CardContentPadding,
    shape: Shape = RenewalTheme.shapes.shape,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor)
    val resolvedBorder = border ?: BorderStroke(1.dp, Stitch.hairline)
    val elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = resolvedBorder
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = resolvedBorder
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/**
 * Interactive renewal row surface shared by list cards. Selection/urgency/inactive
 * states map to Material roles; the touch target never drops below 48dp.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RenewalCardSurface(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    urgent: Boolean = false,
    inactive: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    contentPadding: PaddingValues = DenseCardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RenewalTheme.shapes.shape
    val container = when {
        selected -> Stitch.emeraldPill
        urgent -> Stitch.crimsonPill
        inactive -> Stitch.track
        else -> Stitch.card
    }
    val contentColor = when {
        selected -> Stitch.emeraldInk
        urgent -> Stitch.crimsonInk
        inactive -> Stitch.slate
        else -> Stitch.ink
    }
    val borderColor = when {
        selected -> Stitch.emerald
        urgent -> Stitch.crimson
        else -> Stitch.hairline
    }
    val interaction = remember { MutableInteractionSource() }
    val haptics = RenewalTheme.haptics
    val clickable = if (onClick != null || onLongClick != null) {
        Modifier
            .renewalPressScale(interaction, enabled = onClick != null)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = Stitch.emerald),
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick?.let { action ->
                    {
                        haptics.perform(HapticSemantic.LongPress)
                        action()
                    }
                }
            )
    } else {
        Modifier
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Layout.touchTarget)
            .clip(shape)
            .then(clickable),
        shape = shape,
        color = container,
        contentColor = contentColor,
        border = BorderStroke(Layout.hairline, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/** Rounded-square icon tile used as a category leading visual (10dp shape). */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = Stitch.emeraldPill,
    content: Color = Stitch.emeraldInk,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RenewalTheme.shapes.shape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

/**
 * Decorative concentric rings anchored to the top-right corner of a hero surface
 * (spend summary, forecast, quick-add). Purely visual: no semantics, low alpha,
 * drawn behind the content. Pass `Modifier.matchParentSize()` from a Box.
 */
@Composable
fun HeroRingDecoration(
    modifier: Modifier = Modifier,
    color: Color = RenewalTheme.colors.onHero.toColor(),
    alpha: Float = 0.10f
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.dp.toPx()
        val center = Offset(size.width, 0f)
        val maxRadius = size.minDimension * 1.30f
        listOf(0.40f, 0.58f, 0.76f, 0.94f).forEach { fraction ->
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = maxRadius * fraction,
                center = center,
                style = Stroke(width = strokeWidth)
            )
        }
    }
}
