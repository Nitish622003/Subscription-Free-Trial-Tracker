package com.app.myapplication.ui.design.effects

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeFamily
import com.app.myapplication.ui.design.theme.CardContentPadding
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.SurfaceEffectId
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.min

/**
 * Universal surface renderer. The active [SurfaceEffectId] (chosen independently of the
 * palette theme) decides how every card, list row, dialog, dock, rail, bar, sheet and
 * snackbar is painted:
 *
 *  - GLASS: real backdrop blur (Haze) with low-alpha diagonal tint, film grain, specular
 *    sheen and a luminous refracting rim over the vivid aurora backdrop.
 *  - SOLID: opaque, crisp surface with a hairline outline.
 *  - SOFT: gently elevated surface with diffuse soft shadow and a quiet top light.
 *  - TINTED: theme-washed gradient surface with a colored rim.
 *  - NEUMORPHIC: backdrop-matched surface with dual soft shadows (light + shade) and an
 *    embossed dual-tone rim.
 *  - OUTLINE: flat fill, bold ink border and hard offset shadow.
 */
@Composable
fun Modifier.glassSurface(
    hazeState: HazeState? = null,
    shape: Shape = AppTheme.shapes.card,
    tint: Color = AppTheme.tokens.glassTint.toColor(),
    tintAlpha: Float = AppTheme.tokens.glassAlpha,
    borderColor: Color = AppTheme.tokens.glassBorder.toColor(),
    highlightColor: Color = AppTheme.tokens.glassHighlight.toColor(),
    blurRadius: Dp = AppTheme.tokens.glassBlurDp.dp,
    elevation: Dp = 0.dp,
    fallbackColor: Color = AppTheme.tokens.surface.toColor()
): Modifier {
    val tokens = AppTheme.tokens
    val reduced = AppTheme.reducedMotion
    val effect = AppTheme.effect
    val isDark = tokens.isDark
    val primary = tokens.primary.toColor()
    val primaryContainer = tokens.primaryContainer.toColor()
    val outlineSoft = tokens.outlineSoft.toColor()
    val shadow = tokens.shadowTint.toColor()
    val ink = tokens.onSurface.toColor()
    var m = this

    when (effect) {
        SurfaceEffectId.GLASS -> {
            if (elevation > 0.dp) {
                m = m.shadow(
                    elevation = elevation,
                    shape = shape,
                    clip = false,
                    ambientColor = shadow.copy(alpha = 0.55f),
                    spotColor = primary.copy(alpha = 0.32f)
                )
            }
            m = m.clip(shape)
            val overlayAlpha = (tintAlpha * (if (isDark) 0.80f else 0.68f)).coerceIn(0.34f, 0.64f)
            m = if (hazeState != null && !reduced) {
                m.hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tints = listOf(
                            HazeTint(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        highlightColor.copy(alpha = (overlayAlpha * 1.05f).coerceAtMost(0.5f)),
                                        tint.copy(alpha = overlayAlpha * 0.72f),
                                        tint.copy(alpha = overlayAlpha)
                                    )
                                )
                            )
                        ),
                        blurRadius = blurRadius,
                        noiseFactor = 0.14f,
                        fallbackTint = HazeTint(fallbackColor.copy(alpha = if (isDark) 0.90f else 0.88f))
                    )
                )
            } else {
                m.background(fallbackColor.copy(alpha = if (isDark) 0.90f else 0.88f), shape)
            }
            // Specular top sheen + faint bottom tint.
            m = m.background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (isDark) 0.13f else 0.20f),
                    0.36f to Color.Transparent,
                    0.80f to Color.Transparent,
                    1f to tint.copy(alpha = if (isDark) 0.12f else 0.06f)
                )
            )
            // Luminous refracting edge.
            m = m.border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.55f else 0.95f),
                        borderColor.copy(alpha = if (isDark) 0.30f else 0.65f),
                        borderColor.copy(alpha = if (isDark) 0.16f else 0.35f),
                        primary.copy(alpha = if (isDark) 0.24f else 0.18f)
                    )
                ),
                shape = shape
            )
            return m
        }

        SurfaceEffectId.SOLID -> {
            if (elevation > 0.dp) {
                val ev = min(elevation.value, 8f).dp
                m = m.shadow(
                    elevation = ev,
                    shape = shape,
                    clip = false,
                    ambientColor = shadow.copy(alpha = 0.50f),
                    spotColor = shadow.copy(alpha = 0.50f)
                )
            }
            m = m.clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            fallbackColor,
                            blendArgb(tokens.surface, tokens.background, 0.20f).toColor()
                        )
                    ),
                    shape
                )
                .border(1.dp, outlineSoft.copy(alpha = if (isDark) 0.90f else 0.85f), shape)
            return m
        }

        SurfaceEffectId.SOFT -> {
            val softElevation = min(elevation.value + 10f, 24f).dp
            m = m.shadow(
                elevation = softElevation,
                shape = shape,
                clip = false,
                ambientColor = shadow.copy(alpha = if (isDark) 0.85f else 0.42f),
                spotColor = shadow.copy(alpha = if (isDark) 0.92f else 0.52f)
            )
            m = m.clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            blendArgb(tokens.surface, 0xFFFFFFFF, if (isDark) 0.05f else 0.42f).toColor(),
                            fallbackColor
                        )
                    ),
                    shape
                )
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (isDark) 0.08f else 0.24f),
                        0.42f to Color.Transparent
                    )
                )
                .border(1.dp, outlineSoft.copy(alpha = if (isDark) 0.55f else 0.45f), shape)
            return m
        }

        SurfaceEffectId.TINTED -> {
            if (elevation > 0.dp) {
                m = m.shadow(
                    elevation = min(elevation.value, 10f).dp,
                    shape = shape,
                    clip = false,
                    ambientColor = primary.copy(alpha = 0.30f),
                    spotColor = shadow.copy(alpha = 0.45f)
                )
            }
            val washA = blendArgb(tokens.surface, tokens.primaryContainer, if (isDark) 0.62f else 0.48f).toColor()
            val washB = blendArgb(tokens.surface, tokens.primaryContainer, if (isDark) 0.30f else 0.22f).toColor()
            m = m.clip(shape)
                .background(Brush.linearGradient(listOf(washA, washB, washA)), shape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            primary.copy(alpha = if (isDark) 0.58f else 0.46f),
                            outlineSoft.copy(alpha = 0.55f),
                            primaryContainer.copy(alpha = if (isDark) 0.55f else 0.75f)
                        )
                    ),
                    shape = shape
                )
            return m
        }

        SurfaceEffectId.NEUMORPHIC -> {
            val baseArgb = blendArgb(tokens.surface, tokens.background, 0.52f)
            val topLeft = blendArgb(baseArgb, 0xFFFFFFFF, if (isDark) 0.06f else 0.50f).toColor()
            val base = baseArgb.toColor()
            val bottomRight = blendArgb(baseArgb, 0xFF000000, if (isDark) 0.26f else 0.07f).toColor()
            m = m.drawBehind {
                drawSoftShadow(
                    shape = shape,
                    color = if (isDark) Color.Black.copy(alpha = 0.62f) else shadow.copy(alpha = 0.30f),
                    offsetX = 4.dp.toPx(),
                    offsetY = 5.dp.toPx(),
                    blur = 10.dp.toPx()
                )
                drawSoftShadow(
                    shape = shape,
                    color = Color.White.copy(alpha = if (isDark) 0.10f else 0.92f),
                    offsetX = (-4).dp.toPx(),
                    offsetY = (-4).dp.toPx(),
                    blur = 8.dp.toPx()
                )
            }
            m = m.clip(shape)
                .background(Brush.linearGradient(listOf(topLeft, base, bottomRight)), shape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.24f else 0.88f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (isDark) 0.48f else 0.12f)
                        )
                    ),
                    shape = shape
                )
            return m
        }

        SurfaceEffectId.OUTLINE -> {
            m = m.drawBehind {
                val outline = shape.toOutlinePath(size, layoutDirection, this)
                translate(left = 4.dp.toPx(), top = 4.dp.toPx()) {
                    drawPath(outline, ink.copy(alpha = if (isDark) 0.55f else 0.88f))
                }
            }
            m = m.clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            fallbackColor,
                            blendArgb(tokens.surface, tokens.surfaceHigh, 0.45f).toColor()
                        )
                    ),
                    shape
                )
                .border(
                    width = 1.5.dp,
                    color = ink.copy(alpha = if (isDark) 0.78f else 0.90f),
                    shape = shape
                )
            return m
        }
    }
}

private fun Shape.toOutlinePath(size: Size, layoutDirection: LayoutDirection, density: Density): Path =
    when (val outline = createOutline(size, layoutDirection, density)) {
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Generic -> outline.path
    }

private fun DrawScope.drawSoftShadow(
    shape: Shape,
    color: Color,
    offsetX: Float,
    offsetY: Float,
    blur: Float
) {
    val path = shape.toOutlinePath(size, layoutDirection, this)
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = color.toArgb()
        paint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        native.save()
        native.translate(offsetX, offsetY)
        native.drawPath(path.asAndroidPath(), paint)
        native.restore()
    }
}

/** Surface container with optional press interaction; picks up the active surface effect. */
@Composable
fun GlassCard(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    shape: Shape = AppTheme.shapes.card,
    contentPadding: PaddingValues = CardContentPadding,
    elevation: Dp = 0.dp,
    tintAlpha: Float = AppTheme.tokens.glassAlpha,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val tokens = AppTheme.tokens
    var base = modifier
    if (onClick != null) {
        base = base.pressScale(interaction)
    }
    base = base.glassSurface(
        hazeState = hazeState,
        shape = shape,
        tintAlpha = tintAlpha,
        elevation = elevation
    )
    if (onClick != null) {
        base = base.clickable(
            interactionSource = interaction,
            indication = ripple(color = tokens.primary.toColor()),
            onClickLabel = onClickLabel,
            onClick = onClick
        )
    }
    Column(modifier = base.padding(contentPadding), content = content)
}

/** Floating dock / pill shell. */
@Composable
fun GlassDock(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(percent = 50),
    content: @Composable RowScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    Row(
        modifier = modifier
            .glassSurface(
                hazeState = hazeState,
                shape = shape,
                tintAlpha = (tokens.glassAlpha + 0.14f).coerceAtMost(0.74f),
                blurRadius = (tokens.glassBlurDp + 6f).dp,
                elevation = 18.dp
            )
            .height(Layout.dockHeight)
            .padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
        content = content
    )
}

/** Floating top bar with optional back button and actions. */
@Composable
fun GlassTopBar(
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    title: String = "",
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val tokens = AppTheme.tokens
    val backInteraction = remember { MutableInteractionSource() }
    if (AppTheme.theme.family == AppThemeFamily.SYSTEM_GLASS) {
        IosTopBar(
            hazeState = hazeState,
            modifier = modifier,
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            backContentDescription = backContentDescription,
            actions = actions
        )
        return
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                hazeState = hazeState,
                shape = AppTheme.shapes.pill,
                tintAlpha = (tokens.glassAlpha + 0.12f).coerceAtMost(0.70f),
                elevation = 8.dp
            )
            .height(Layout.topBarHeight)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .pressScale(backInteraction)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = backInteraction,
                        indication = ripple(bounded = false, color = tokens.primary.toColor()),
                        onClickLabel = backContentDescription,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Back,
                    contentDescription = backContentDescription,
                    tint = tokens.onSurface.toColor(),
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (title.isNotEmpty()) {
                val titleStyle = AppTheme.type.titleLarge
                Text(
                    text = title,
                    style = titleStyle,
                    color = tokens.onSurface.toColor(),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 13.sp,
                        maxFontSize = titleStyle.fontSize,
                        stepSize = 0.5.sp
                    )
                )
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

/**
 * Bottom sheet with an effect-aware panel. Uses Material 3 [ModalBottomSheet] for
 * a11y/scrim/drag behaviour but draws the panel surface itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSheet(
    hazeState: HazeState?,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = tokens.onSurface.toColor(),
        scrimColor = tokens.scrim.toColor(),
        tonalElevation = 0.dp,
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(
                    hazeState = hazeState,
                    shape = AppTheme.shapes.sheet,
                    tintAlpha = (tokens.glassAlpha + 0.12f).coerceAtMost(0.72f),
                    blurRadius = (tokens.glassBlurDp + 10f).dp
                )
                .padding(horizontal = Spacing.lg)
                .padding(top = Spacing.md, bottom = Spacing.xl)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = Spacing.md)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(tokens.outline.toColor().copy(alpha = 0.55f))
            )
            content()
        }
    }
}

/**
 * Native-style top bar for the SYSTEM_GLASS family: a translucent navigation bar
 * with a centred title, blue back chevron and a hairline separator - no floating pill.
 * The surface effect still applies, so Cupertino can be paired with any effect.
 */
@Composable
private fun IosTopBar(
    hazeState: HazeState?,
    modifier: Modifier,
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    backContentDescription: String?,
    actions: @Composable RowScope.() -> Unit
) {
    val tokens = AppTheme.tokens
    val backInteraction = remember { MutableInteractionSource() }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(
                    hazeState = hazeState,
                    shape = RectangleShape,
                    tintAlpha = (tokens.glassAlpha + 0.10f).coerceAtMost(0.72f),
                    blurRadius = 18.dp
                )
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = backInteraction,
                            indication = ripple(bounded = false, color = tokens.primary.toColor()),
                            onClickLabel = backContentDescription,
                            onClick = onBack
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Back,
                        contentDescription = backContentDescription,
                        tint = tokens.primary.toColor(),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (title.isNotEmpty()) {
                    val titleStyle = AppTheme.type.titleLarge
                    Text(
                        text = title,
                        style = titleStyle,
                        color = tokens.onSurface.toColor(),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 13.sp,
                            maxFontSize = titleStyle.fontSize,
                            stepSize = 0.5.sp
                        )
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            actions()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(tokens.outlineSoft.toColor())
        )
    }
}
