package com.app.myapplication.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.app.myapplication.ui.theme.RenewalShapes
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType
import com.app.myapplication.ui.theme.toColor
import com.app.myapplication.ui.theme.BRAND_ADOBE
import com.app.myapplication.ui.theme.BRAND_CLAUDE
import com.app.myapplication.ui.theme.BRAND_FIGMA
import com.app.myapplication.ui.theme.BRAND_GOOGLE_ONE
import com.app.myapplication.ui.theme.BRAND_ICLOUD
import com.app.myapplication.ui.theme.BRAND_NETFLIX
import com.app.myapplication.ui.theme.BRAND_NOTION
import com.app.myapplication.ui.theme.BRAND_ONEPASS
import com.app.myapplication.ui.theme.BRAND_SPOTIFY
import com.app.myapplication.ui.theme.BRAND_YOUTUBE
import com.app.myapplication.ui.theme.STITCH_COBALT
import com.app.myapplication.ui.theme.STITCH_CRIMSON_INK
import com.app.myapplication.ui.theme.STITCH_DIALOG_SHADOW
import com.app.myapplication.ui.theme.STITCH_EMERALD_INK
import com.app.myapplication.ui.theme.STITCH_INK
import com.app.myapplication.ui.theme.STITCH_METAL_END
import com.app.myapplication.ui.theme.STITCH_METAL_GLOW
import com.app.myapplication.ui.theme.STITCH_METAL_SHADOW
import com.app.myapplication.ui.theme.STITCH_METAL_TOP
import com.app.myapplication.ui.theme.STITCH_OBSIDIAN
import com.app.myapplication.ui.theme.STITCH_PALETTE_AMBER_INK
import com.app.myapplication.ui.theme.STITCH_PALETTE_VIOLET
import com.app.myapplication.ui.theme.STITCH_SCRIM

/**
 * Flagship (Stitch) design primitives: canvas, white surface cards with hairline rings,
 * obsidian metal-pass heroes, emerald / cobalt / amber / crimson pills, monograms,
 * switches, segmented pills, inputs and overlay dialogs. Every screen composes these
 * so the 24 reference layouts stay pixel-consistent.
 */
object Stitch {
    val colors: com.app.myapplication.ui.theme.RenewalColors
        @Composable @ReadOnlyComposable get() = RenewalTheme.colors

    val isDark: Boolean @Composable @ReadOnlyComposable get() = RenewalTheme.colors.isDark

    val canvas: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.background.toColor()
    val card: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.surface.toColor()
    val track: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.surfaceVariant.toColor()
    val ink: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onBackground.toColor()
    val slate: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onSurfaceVariant.toColor()
    val obsidian: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.obsidian.toColor()
    val onObsidian: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onObsidian.toColor()
    val emerald: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.emerald.toColor()
    val emeraldInk: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.emeraldInk.toColor()
    val emeraldSolid: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.emeraldSolid.toColor()
    val onEmeraldSolid: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onEmeraldSolid.toColor()
    val emeraldPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.emeraldPill.toColor()
    val onEmeraldPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onEmeraldPill.toColor()
    val cobalt: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.cobalt.toColor()
    val cobaltInk: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.cobaltInk.toColor()
    val cobaltPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.cobaltPill.toColor()
    val onCobaltPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onCobaltPill.toColor()
    val amber: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.amber.toColor()
    val amberInk: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.amberInk.toColor()
    val amberPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.amberPill.toColor()
    val onAmberPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onAmberPill.toColor()
    val crimson: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.crimson.toColor()
    val crimsonInk: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.crimsonInk.toColor()
    val crimsonSolid: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.crimsonSolid.toColor()
    val onCrimsonSolid: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.onCrimsonSolid.toColor()
    val crimsonPill: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.crimsonPill.toColor()
    val hairline: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.hairline.toColor()
    val frame: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.hairline.toColor()
    val heroStart: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.heroStart.toColor()
    val heroEnd: Color @Composable @ReadOnlyComposable get() = RenewalTheme.colors.heroEnd.toColor()
    val obsidianCore: Color @Composable @ReadOnlyComposable get() = STITCH_OBSIDIAN.toColor()
    val white: Color get() = Color.White
    val scrim: Color @Composable @ReadOnlyComposable get() = STITCH_SCRIM.toColor()
    val selectedSegment: Color
        @Composable @ReadOnlyComposable get() = if (RenewalTheme.colors.isDark) RenewalTheme.colors.surfaceContainerHigh.toColor() else RenewalTheme.colors.surface.toColor()
    val shadowTint: Color @Composable @ReadOnlyComposable get() = if (RenewalTheme.colors.isDark) Color.Black else RenewalTheme.colors.shadowTint.toColor()
}

/** Position-aware shape inside a grouped stack (3dp gap): 20dp outer corners, 5dp inner. */
fun RenewalShapes.rowShape(index: Int, count: Int): Shape = when {
    count <= 1 -> rowSingleShape
    index == 0 -> rowFirstShape
    index == count - 1 -> rowLastShape
    else -> rowMiddleShape
}

// ---------------------------------------------------------------------------
// Text shortcuts
// ---------------------------------------------------------------------------

@Composable
fun StitchTitle(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 23.sp,
    color: Color = Stitch.ink,
    weight: FontWeight = FontWeight.SemiBold,
    maxLines: Int = 1
) {
    Text(
        text = text,
        style = StitchType.display(size, weight, lineHeight = (size.value * 1.25f).sp, tracking = (-0.25).sp),
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun StitchBody(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 13.sp,
    color: Color = Stitch.slate,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    tabular: Boolean = false,
    textAlign: TextAlign? = null
) {
    Text(
        text = text,
        style = StitchType.sans(size, weight, lineHeight = (size.value * 1.42f).sp, tabular = tabular),
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign
    )
}

@Composable
fun StitchMoney(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.5.sp,
    color: Color = Stitch.ink,
    weight: FontWeight = FontWeight.SemiBold,
    maxLines: Int = 1
) {
    Text(
        text = text,
        style = StitchType.display(size, weight, lineHeight = (size.value * 1.3f).sp, tracking = (-0.1).sp, tabular = true),
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun StitchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = StitchType.display(13.sp, FontWeight.SemiBold, lineHeight = 18.sp, tracking = 0.sp),
            color = Stitch.ink
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = StitchType.sans(12.sp, FontWeight.Normal, tabular = true),
                color = Stitch.slate,
                maxLines = 1
            )
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = StitchType.sans(12.sp, FontWeight.SemiBold),
                color = Stitch.emeraldInk,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------

/** White card with hairline ring + soft 1dp elevation; squircle 20dp default. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RenewalTheme.shapes.shape,
    containerColor: Color = Stitch.card,
    contentColor: Color = Stitch.ink,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    border: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = if (border) {
        Modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, Stitch.hairline, shape)
    } else {
        Modifier.clip(shape).background(containerColor)
    }
    val clickMod = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Column(modifier = modifier.then(base).then(clickMod).padding(contentPadding), content = content)
}

/** Obsidian metal-pass hero panel from the reference CSS (`metal-pass`). */
@Composable
fun MetalPassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RenewalTheme.shapes.shape,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    emeraldGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(12.dp, shape, ambientColor = STITCH_METAL_SHADOW.toColor(), spotColor = STITCH_METAL_SHADOW.toColor())
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = listOf(STITCH_METAL_TOP.toColor(), STITCH_OBSIDIAN.toColor(), STITCH_METAL_END.toColor()),
                    center = Offset.Zero,
                    radius = 1500f
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    ) {
        if (emeraldGlow) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(STITCH_METAL_GLOW.toColor(), Color.Transparent),
                            center = Offset(1200f, 0f),
                            radius = 900f
                        )
                    )
            )
        }
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StitchDivider(modifier: Modifier = Modifier, color: Color = Stitch.hairline) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

// ---------------------------------------------------------------------------
// Round icon buttons
// ---------------------------------------------------------------------------

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    container: Color = Stitch.card,
    tint: Color = Stitch.ink,
    bordered: Boolean = true
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(container)
            .then(if (bordered) Modifier.border(1.dp, Stitch.hairline, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

// ---------------------------------------------------------------------------
// Pills
// ---------------------------------------------------------------------------

@Composable
fun StitchPill(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    leadingIcon: ImageVector? = null,
    iconSize: TextUnit = 12.sp,
    textSize: TextUnit = 12.sp,
    weight: FontWeight = FontWeight.SemiBold,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 3.dp,
    tabular: Boolean = false,
    maxLines: Int = 1
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (dot != null) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
        }
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size((iconSize.value).dp))
        }
        Text(
            text = text,
            style = StitchType.sans(textSize, weight, lineHeight = (textSize.value * 1.3f).sp, tabular = tabular),
            color = content,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmeraldPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    StitchPill(text, Stitch.emeraldPill, Stitch.onEmeraldPill, modifier, leadingIcon = icon)

@Composable
fun CrimsonPill(text: String, modifier: Modifier = Modifier, dot: Boolean = false, icon: ImageVector? = null) =
    StitchPill(text, Stitch.crimsonPill, Stitch.crimsonInk, modifier, dot = if (dot) Stitch.crimson else null, leadingIcon = icon)

@Composable
fun SolidCrimsonPill(text: String, modifier: Modifier = Modifier, dot: Boolean = true) =
    StitchPill(text, Stitch.crimsonSolid, Stitch.onCrimsonSolid, modifier, dot = if (dot) Stitch.onCrimsonSolid else null, tabular = true)

@Composable
fun CobaltPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    StitchPill(text, Stitch.cobaltPill, Stitch.onCobaltPill, modifier, leadingIcon = icon)

@Composable
fun AmberPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) =
    StitchPill(text, Stitch.amberPill, Stitch.onAmberPill, modifier, leadingIcon = icon)

@Composable
fun TrackPill(text: String, modifier: Modifier = Modifier) =
    StitchPill(text, Stitch.track, Stitch.ink, modifier, tabular = true)

@Composable
fun CanvasPill(text: String, modifier: Modifier = Modifier) =
    StitchPill(text, Stitch.canvas, Stitch.ink, modifier, tabular = true)

@Composable
fun InkPill(text: String, modifier: Modifier = Modifier) =
    StitchPill(text, Stitch.ink, Stitch.card, modifier, tabular = true)

@Composable
fun ObsidianPill(text: String, modifier: Modifier = Modifier) =
    StitchPill(text, Stitch.obsidian, Stitch.onObsidian, modifier, tabular = true)

@Composable
fun WhitePill(text: String, modifier: Modifier = Modifier, content: Color = Stitch.ink) =
    StitchPill(text, Stitch.card, content, modifier, tabular = true)

// ---------------------------------------------------------------------------
// Monograms
// ---------------------------------------------------------------------------

private val MONOGRAM_BRANDS = mapOf(
    "netflix" to BRAND_NETFLIX,
    "icloud" to BRAND_ICLOUD,
    "figma" to BRAND_FIGMA,
    "1password" to BRAND_ONEPASS,
    "chatgpt" to STITCH_INK,
    "spotify" to BRAND_SPOTIFY,
    "adobe" to BRAND_ADOBE,
    "notion" to BRAND_NOTION,
    "youtube" to BRAND_YOUTUBE,
    "google" to BRAND_GOOGLE_ONE,
    "claude" to BRAND_CLAUDE,
    "apple" to STITCH_INK
)

fun serviceBrandColor(name: String): Long {
    val lower = name.lowercase()
    MONOGRAM_BRANDS.forEach { (key, color) -> if (lower.contains(key)) return color }
    val palette = listOf(STITCH_OBSIDIAN, STITCH_COBALT, STITCH_EMERALD_INK, STITCH_PALETTE_AMBER_INK, STITCH_CRIMSON_INK, STITCH_PALETTE_VIOLET)
    return palette[(name.hashCode() and Int.MAX_VALUE) % palette.size]
}

fun serviceInitial(name: String): String =
    name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "•"

@Composable
fun Monogram(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    container: Color = Stitch.obsidian,
    content: Color = Stitch.card,
    radius: Dp = 12.dp,
    textSize: TextUnit = 15.sp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = StitchType.display(textSize, FontWeight.Bold, lineHeight = (textSize.value * 1.1f).sp, tracking = 0.sp),
            color = content,
            maxLines = 1
        )
    }
}

private enum class ServiceBrandKind {
    NETFLIX, SPOTIFY, ICLOUD, FIGMA, ONE_PASSWORD, CHATGPT, CLAUDE, ADOBE, NOTION, YOUTUBE, GOOGLE
}

private fun matchServiceBrand(name: String): ServiceBrandKind? {
    val lower = name.lowercase()
    return when {
        lower.contains("netflix") -> ServiceBrandKind.NETFLIX
        lower.contains("spotify") -> ServiceBrandKind.SPOTIFY
        lower.contains("icloud") || lower.contains("apple") -> ServiceBrandKind.ICLOUD
        lower.contains("figma") -> ServiceBrandKind.FIGMA
        lower.contains("1password") || lower.contains("onepass") -> ServiceBrandKind.ONE_PASSWORD
        lower.contains("chatgpt") || lower.contains("openai") -> ServiceBrandKind.CHATGPT
        lower.contains("claude") || lower.contains("anthropic") -> ServiceBrandKind.CLAUDE
        lower.contains("adobe") || lower.contains("creative cloud") -> ServiceBrandKind.ADOBE
        lower.contains("notion") -> ServiceBrandKind.NOTION
        lower.contains("youtube") -> ServiceBrandKind.YOUTUBE
        lower.contains("google") -> ServiceBrandKind.GOOGLE
        else -> null
    }
}

@Composable
fun ServiceMonogram(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    textSize: TextUnit = 15.sp,
    onDarkSurface: Boolean = false,
    radius: Dp = 12.dp
) {
    val brand = matchServiceBrand(name)
    if (brand == null) {
        val tileContainer = if (onDarkSurface) Color.White.copy(alpha = 0.08f) else serviceBrandColor(name).toColor()
        val tileBorder = if (onDarkSurface) Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(radius)) else Modifier
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(radius))
                .background(tileContainer)
                .then(tileBorder),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = serviceInitial(name),
                style = StitchType.display(textSize, FontWeight.Bold, lineHeight = (textSize.value * 1.1f).sp, tracking = 0.sp),
                color = Stitch.white,
                maxLines = 1
            )
        }
        return
    }
    val frostedContainer = Color.White.copy(alpha = 0.08f)
    val tileColor = if (onDarkSurface) {
        frostedContainer
    } else {
        when (brand) {
            ServiceBrandKind.NETFLIX -> BRAND_NETFLIX.toColor()
            ServiceBrandKind.SPOTIFY -> BRAND_SPOTIFY.toColor()
            ServiceBrandKind.ICLOUD -> BRAND_ICLOUD.toColor()
            ServiceBrandKind.FIGMA -> BRAND_FIGMA.toColor()
            ServiceBrandKind.ONE_PASSWORD -> BRAND_ONEPASS.toColor()
            ServiceBrandKind.CHATGPT -> BRAND_NETFLIX.toColor()
            ServiceBrandKind.CLAUDE -> BRAND_CLAUDE.toColor()
            ServiceBrandKind.ADOBE -> BRAND_ADOBE.toColor()
            ServiceBrandKind.NOTION -> Stitch.card
            ServiceBrandKind.YOUTUBE -> BRAND_YOUTUBE.toColor()
            ServiceBrandKind.GOOGLE -> Stitch.card
        }
    }
    val tileShape = RoundedCornerShape(radius)
    val borderMod = when {
        onDarkSurface -> Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), tileShape)
        brand == ServiceBrandKind.NOTION || brand == ServiceBrandKind.GOOGLE -> Modifier.border(1.dp, Stitch.hairline, tileShape)
        else -> Modifier
    }
    val figmaRed = BRAND_ADOBE.toColor()
    val figmaCoral = BRAND_CLAUDE.toColor()
    val figmaBlue = BRAND_ICLOUD.toColor()
    val figmaGreen = BRAND_SPOTIFY.toColor()
    val figmaViolet = STITCH_PALETTE_VIOLET.toColor()
    val youtubeRed = BRAND_YOUTUBE.toColor()
    val spotifyGreen = BRAND_SPOTIFY.toColor()
    val icloudBlue = BRAND_ICLOUD.toColor()
    val onepassBlue = BRAND_ONEPASS.toColor()
    val claudeTerracotta = BRAND_CLAUDE.toColor()
    val amberAccent = STITCH_PALETTE_AMBER_INK.toColor()
    val inkColor = Stitch.ink
    val white = Stitch.white

    Box(
        modifier = modifier
            .size(size)
            .clip(tileShape)
            .background(tileColor)
            .then(borderMod),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.54f)) {
            val w = this.size.width
            val h = this.size.height
            when (brand) {
                ServiceBrandKind.NETFLIX -> {
                    val accent = youtubeRed
                    val barW = w * 0.22f
                    drawRect(color = accent, topLeft = Offset(w * 0.14f, h * 0.06f), size = Size(barW, h * 0.88f))
                    drawRect(color = accent, topLeft = Offset(w * 0.64f, h * 0.06f), size = Size(barW, h * 0.88f))
                    val diag = Path().apply {
                        moveTo(w * 0.14f, h * 0.06f)
                        lineTo(w * 0.36f, h * 0.06f)
                        lineTo(w * 0.86f, h * 0.94f)
                        lineTo(w * 0.64f, h * 0.94f)
                        close()
                    }
                    drawPath(path = diag, color = accent)
                }
                ServiceBrandKind.SPOTIFY -> {
                    val waveColor = if (onDarkSurface) spotifyGreen else white
                    drawCircle(
                        color = waveColor.copy(alpha = if (onDarkSurface) 0.18f else 0.18f),
                        radius = w * 0.54f,
                        center = Offset(w / 2f, h / 2f)
                    )
                    val strokes = listOf(
                        Triple(0.32f, 0.18f, 0.13f),
                        Triple(0.51f, 0.22f, 0.115f),
                        Triple(0.69f, 0.27f, 0.10f)
                    )
                    strokes.forEach { (yFrac, insetFrac, strokeFrac) ->
                        val p = Path().apply {
                            moveTo(w * insetFrac, h * (yFrac + 0.03f))
                            quadraticTo(w * 0.5f, h * (yFrac - 0.12f), w * (1f - insetFrac), h * (yFrac + 0.06f))
                        }
                        drawPath(
                            path = p,
                            color = waveColor,
                            style = Stroke(width = w * strokeFrac, cap = StrokeCap.Round)
                        )
                    }
                }
                ServiceBrandKind.ICLOUD -> {
                    val cloudColor = if (onDarkSurface) icloudBlue else white
                    val baseTop = h * 0.44f
                    val baseHeight = h * 0.36f
                    drawRoundRect(
                        color = cloudColor,
                        topLeft = Offset(w * 0.06f, baseTop),
                        size = Size(w * 0.88f, baseHeight),
                        cornerRadius = CornerRadius(baseHeight / 2f, baseHeight / 2f)
                    )
                    drawCircle(color = cloudColor, radius = w * 0.24f, center = Offset(w * 0.43f, h * 0.42f))
                    drawCircle(color = cloudColor, radius = w * 0.17f, center = Offset(w * 0.68f, h * 0.48f))
                    drawCircle(color = cloudColor, radius = w * 0.16f, center = Offset(w * 0.24f, h * 0.56f))
                }
                ServiceBrandKind.FIGMA -> {
                    val r = w * 0.165f
                    val leftX = w * 0.335f
                    val rightX = w * 0.665f
                    val topY = h * 0.17f
                    val midY = h * 0.50f
                    val botY = h * 0.83f
                    // Top-left orange rounded pill
                    drawRoundRect(
                        color = figmaRed,
                        topLeft = Offset(leftX - r, topY - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r, r)
                    )
                    drawRect(color = figmaRed, topLeft = Offset(leftX, topY - r), size = Size(r, r * 2f))
                    // Top-right coral
                    drawRoundRect(
                        color = figmaCoral,
                        topLeft = Offset(rightX - r, topY - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Mid-left violet
                    drawRoundRect(
                        color = figmaViolet,
                        topLeft = Offset(leftX - r, midY - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Mid-right cyan circle
                    drawCircle(color = figmaBlue, radius = r, center = Offset(rightX, midY))
                    // Bottom-left green
                    drawRoundRect(
                        color = figmaGreen,
                        topLeft = Offset(leftX - r, botY - r),
                        size = Size(r * 2f, r * 2f),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                ServiceBrandKind.ONE_PASSWORD -> {
                    val ringColor = if (onDarkSurface) onepassBlue else white
                    drawCircle(
                        color = ringColor,
                        radius = w * 0.42f,
                        center = Offset(w / 2f, h / 2f),
                        style = Stroke(width = w * 0.16f)
                    )
                    drawCircle(
                        color = ringColor,
                        radius = w * 0.15f,
                        center = Offset(w / 2f, h * 0.46f)
                    )
                    drawLine(
                        color = ringColor,
                        start = Offset(w / 2f, h * 0.48f),
                        end = Offset(w / 2f, h * 0.68f),
                        strokeWidth = w * 0.11f,
                        cap = StrokeCap.Round
                    )
                }
                ServiceBrandKind.CHATGPT -> {
                    val markColor = if (onDarkSurface) spotifyGreen else white
                    val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    for (i in 0 until 6) {
                        val angleRad = Math.toRadians((i * 60.0) - 90.0)
                        val cx = w / 2f + kotlin.math.cos(angleRad).toFloat() * w * 0.21f
                        val cy = h / 2f + kotlin.math.sin(angleRad).toFloat() * h * 0.21f
                        drawCircle(
                            color = markColor,
                            radius = w * 0.19f,
                            center = Offset(cx, cy),
                            style = stroke
                        )
                    }
                }
                ServiceBrandKind.CLAUDE -> {
                    val markColor = if (onDarkSurface) claudeTerracotta else white
                    val cx = w / 2f
                    val cy = h / 2f
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(i * 45.0)
                        val inner = w * 0.10f
                        val outer = if (i % 2 == 0) w * 0.45f else w * 0.34f
                        drawLine(
                            color = markColor,
                            start = Offset(cx + kotlin.math.cos(angle).toFloat() * inner, cy + kotlin.math.sin(angle).toFloat() * inner),
                            end = Offset(cx + kotlin.math.cos(angle).toFloat() * outer, cy + kotlin.math.sin(angle).toFloat() * outer),
                            strokeWidth = w * 0.12f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                ServiceBrandKind.ADOBE -> {
                    val markColor = if (onDarkSurface) youtubeRed else white
                    val left = Path().apply {
                        moveTo(w * 0.12f, h * 0.88f)
                        lineTo(w * 0.44f, h * 0.12f)
                        lineTo(w * 0.12f, h * 0.12f)
                        close()
                    }
                    val right = Path().apply {
                        moveTo(w * 0.88f, h * 0.88f)
                        lineTo(w * 0.56f, h * 0.12f)
                        lineTo(w * 0.88f, h * 0.12f)
                        close()
                    }
                    drawPath(left, color = markColor)
                    drawPath(right, color = markColor)
                    drawLine(
                        color = markColor,
                        start = Offset(w * 0.40f, h * 0.72f),
                        end = Offset(w * 0.60f, h * 0.72f),
                        strokeWidth = w * 0.14f,
                        cap = StrokeCap.Round
                    )
                }
                ServiceBrandKind.NOTION -> {
                    val fg = if (onDarkSurface) white else inkColor
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(w * 0.10f, h * 0.10f),
                        size = Size(w * 0.80f, h * 0.80f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                        style = Stroke(width = w * 0.10f)
                    )
                    drawLine(
                        color = fg,
                        start = Offset(w * 0.34f, h * 0.70f),
                        end = Offset(w * 0.34f, h * 0.30f),
                        strokeWidth = w * 0.11f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = fg,
                        start = Offset(w * 0.34f, h * 0.30f),
                        end = Offset(w * 0.66f, h * 0.70f),
                        strokeWidth = w * 0.11f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = fg,
                        start = Offset(w * 0.66f, h * 0.70f),
                        end = Offset(w * 0.66f, h * 0.30f),
                        strokeWidth = w * 0.11f,
                        cap = StrokeCap.Round
                    )
                }
                ServiceBrandKind.YOUTUBE -> {
                    val fg = if (onDarkSurface) youtubeRed else white
                    val play = Path().apply {
                        moveTo(w * 0.32f, h * 0.22f)
                        lineTo(w * 0.80f, h * 0.50f)
                        lineTo(w * 0.32f, h * 0.78f)
                        close()
                    }
                    drawPath(play, color = fg)
                }
                ServiceBrandKind.GOOGLE -> {
                    val arcStroke = Stroke(width = w * 0.16f, cap = StrokeCap.Round)
                    val arcInset = w * 0.12f
                    val arcSize = Size(w - arcInset * 2f, h - arcInset * 2f)
                    drawArc(
                        color = figmaRed,
                        startAngle = 205f,
                        sweepAngle = 85f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = arcSize,
                        style = arcStroke
                    )
                    drawArc(
                        color = figmaBlue,
                        startAngle = 295f,
                        sweepAngle = 80f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = arcSize,
                        style = arcStroke
                    )
                    drawArc(
                        color = figmaGreen,
                        startAngle = 25f,
                        sweepAngle = 85f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = arcSize,
                        style = arcStroke
                    )
                    drawArc(
                        color = amberAccent,
                        startAngle = 115f,
                        sweepAngle = 80f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = arcSize,
                        style = arcStroke
                    )
                }
            }
        }
    }
}

@Composable
fun IconMonogram(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    container: Color = Stitch.track,
    content: Color = Stitch.ink,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

// ---------------------------------------------------------------------------
// Rows
// ---------------------------------------------------------------------------

/**
 * Card row inside grouped stacks or standalone cards. 20dp horizontal inset,
 * 14dp vertical rhythm, hairline ring and 52dp minimum height.
 */
@Composable
fun StitchRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    shape: Shape = RenewalTheme.shapes.shape,
    container: Color = Stitch.card,
    titleColor: Color = Stitch.ink,
    subtitleColor: Color = Stitch.slate,
    horizontalPadding: Dp = 20.dp,
    verticalPadding: Dp = 14.dp,
    minHeight: Dp = 52.dp,
    border: Boolean = true,
    titleStyle: TextStyle = StitchType.display(14.5.sp, FontWeight.SemiBold, lineHeight = 19.sp, tracking = (-0.1).sp),
    subtitleStyle: TextStyle = StitchType.sans(12.5.sp, FontWeight.Normal, lineHeight = 17.sp)
) {
    val base = if (border) {
        Modifier
            .clip(shape)
            .background(container)
            .border(1.dp, Stitch.hairline, shape)
    } else {
        Modifier.clip(shape).background(container)
    }
    val clickMod = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(base)
            .then(clickMod)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (leading != null) leading()
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, tint = Stitch.slate, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = titleStyle,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = subtitleStyle,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                trailing()
            }
        }
    }
}

/** Settings-style row: 20dp slate icon, 14sp medium title, optional sub + value + chevron. */
@Composable
fun StitchSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    value: String? = null,
    valueColor: Color = Stitch.slate,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    shape: Shape = RenewalTheme.shapes.shape,
    container: Color = Stitch.card,
    horizontalPadding: Dp = 20.dp,
    verticalPadding: Dp = 14.dp,
    titleColor: Color = Stitch.ink
) {
    val base = Modifier
        .clip(shape)
        .background(container)
        .border(1.dp, Stitch.hairline, shape)
    val clickMod = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(base)
            .then(clickMod)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leading != null) leading()
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = Stitch.slate, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = StitchType.sans(14.sp, FontWeight.Medium, lineHeight = 19.sp),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = StitchType.sans(12.sp, FontWeight.Normal, lineHeight = 16.sp),
                    color = Stitch.slate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = StitchType.sans(13.sp, FontWeight.Medium, lineHeight = 18.sp, tabular = true),
                color = valueColor,
                maxLines = 1
            )
        }
        if (trailing != null) {
            Row(verticalAlignment = Alignment.CenterVertically) { trailing() }
        }
        if (showChevron) {
            Icon(
                imageVector = Ms.ChevronRight,
                contentDescription = null,
                tint = Stitch.slate,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Stacked group of rows with 3dp segment gaps and position-aware squircles. */
@Composable
fun <T> StitchGroup(
    items: List<T>,
    modifier: Modifier = Modifier,
    spacing: Dp = 3.dp,
    row: @Composable (item: T, index: Int, shape: Shape) -> Unit
) {
    val shapes = RenewalTheme.shapes
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.forEachIndexed { index, item ->
            row(item, index, shapes.rowShape(index, items.size))
        }
    }
}

// ---------------------------------------------------------------------------
// Switch
// ---------------------------------------------------------------------------

/** 44x24 Stitch switch: emerald when on, track when off, 20dp card knob. */
@Composable
fun StitchSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, label = "stitchSwitch")
    val track = if (checked) Stitch.emerald else Stitch.track
    Box(
        modifier = modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(CircleShape)
            .background(track)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = 2.dp)
                .offsetX(offset)
                .size(20.dp)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) Stitch.white else Stitch.card)
        )
    }
}

private fun Modifier.offsetX(x: Dp): Modifier = this.then(Modifier.offset(x = x))

// ---------------------------------------------------------------------------
// Segmented controls + chips
// ---------------------------------------------------------------------------

/** Track pill segmented control (Auth mode, Insights range, Add type, Add cycle). */
@Composable
fun StitchSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    textSize: TextUnit = 13.sp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Stitch.track)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(CircleShape)
                    .then(
                        if (selected) Modifier.background(Stitch.selectedSegment)
                        else Modifier
                    )
                    .clickable(role = Role.Tab, onClick = { onSelect(index) })
                    .semantics { this.selected = selected },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = StitchType.sans(textSize, if (selected) FontWeight.SemiBold else FontWeight.Medium),
                    color = if (selected) Stitch.ink else Stitch.slate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Dark selected chip used by Appearance theme picker / onboarding choice grids. */
@Composable
fun StitchChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Stitch.obsidian else Stitch.canvas)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = StitchType.sans(12.sp, if (selected) FontWeight.SemiBold else FontWeight.Medium, tabular = true),
            color = if (selected) Stitch.onObsidian else Stitch.ink,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

/** Filter/triage pill: obsidian when selected, card otherwise. */
@Composable
fun StitchFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Color? = null
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) Stitch.ink else Stitch.card)
            .then(if (selected) Modifier else Modifier.border(1.dp, Stitch.hairline, CircleShape))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dot != null) Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
        Text(
            text = label,
            style = StitchType.sans(12.sp, if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) Stitch.card else Stitch.ink,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// Buttons
// ---------------------------------------------------------------------------

enum class StitchButtonKind {
    EMERALD, EMERALD_INK, OBSIDIAN, CRIMSON, CRIMSON_PILL, EMERALD_PILL,
    CARD, CANVAS, TRACK, OUTLINE, TEXT
}

@Composable
fun StitchButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: StitchButtonKind = StitchButtonKind.EMERALD,
    icon: ImageVector? = null,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 48.dp,
    textSize: TextUnit = 13.5.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    useDisplayFont: Boolean = false
) {
    val active = enabled && !loading
    val container = when (kind) {
        StitchButtonKind.EMERALD -> Stitch.emeraldSolid
        StitchButtonKind.EMERALD_INK -> Stitch.emeraldSolid
        StitchButtonKind.OBSIDIAN -> Stitch.obsidian
        StitchButtonKind.CRIMSON -> Stitch.crimsonSolid
        StitchButtonKind.CRIMSON_PILL -> Stitch.crimsonPill
        StitchButtonKind.EMERALD_PILL -> Stitch.emeraldPill
        StitchButtonKind.CARD -> Stitch.card
        StitchButtonKind.CANVAS -> Stitch.canvas
        StitchButtonKind.TRACK -> Stitch.track
        StitchButtonKind.OUTLINE, StitchButtonKind.TEXT -> Color.Transparent
    }
    val content = when (kind) {
        StitchButtonKind.EMERALD, StitchButtonKind.EMERALD_INK -> Stitch.onEmeraldSolid
        StitchButtonKind.OBSIDIAN -> Stitch.onObsidian
        StitchButtonKind.CRIMSON -> Stitch.onCrimsonSolid
        StitchButtonKind.CRIMSON_PILL -> Stitch.crimsonInk
        StitchButtonKind.EMERALD_PILL -> Stitch.onEmeraldPill
        StitchButtonKind.CARD, StitchButtonKind.CANVAS, StitchButtonKind.TRACK,
        StitchButtonKind.OUTLINE -> Stitch.ink
        StitchButtonKind.TEXT -> Stitch.emeraldInk
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha by animateFloatAsState(if (!active) 0.45f else if (pressed) 0.88f else 1f, label = "stitchBtnAlpha")
    val shape = CircleShape
    Row(
        modifier = modifier
            .heightIn(min = height)
            .clip(shape)
            .then(if (kind == StitchButtonKind.OUTLINE) Modifier.border(1.dp, Stitch.track, shape) else Modifier)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val tint = content.copy(alpha = content.alpha * alpha)
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = tint, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = if (useDisplayFont) {
                StitchType.display(textSize, FontWeight.SemiBold, lineHeight = (textSize.value * 1.3f).sp, tracking = (-0.1).sp)
            } else {
                StitchType.sans(textSize, FontWeight.SemiBold, lineHeight = (textSize.value * 1.3f).sp)
            },
            color = tint,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun StitchTextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Stitch.emeraldInk,
    size: TextUnit = 12.sp,
    weight: FontWeight = FontWeight.SemiBold
) {
    Text(
        text = label,
        style = StitchType.sans(size, weight),
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        maxLines = 1
    )
}

// ---------------------------------------------------------------------------
// Inputs
// ---------------------------------------------------------------------------

@Composable
fun StitchBasicField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    style: TextStyle = StitchType.sans(14.5.sp, FontWeight.Medium),
    color: Color = Stitch.ink,
    placeholderColor: Color = Stitch.slate.copy(alpha = 0.55f),
    singleLine: Boolean = true,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    cursorColor: Color = Stitch.emerald
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(cursorColor),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty() && placeholder != null) {
                    Text(text = placeholder, style = style, color = placeholderColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                inner()
            }
        }
    )
}

/** Stacked credential-style input row (`label` over inline text field) used inside cards. */
@Composable
fun StitchInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    password: Boolean = false,
    labelTrailing: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    var revealed by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = StitchType.sans(11.sp, FontWeight.SemiBold),
                color = Stitch.slate
            )
            if (labelTrailing != null) labelTrailing()
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StitchBasicField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = placeholder,
                style = StitchType.sans(14.5.sp, FontWeight.Medium),
                singleLine = true,
                enabled = enabled,
                keyboardOptions = keyboardOptions,
                visualTransformation = if (password && !revealed) PasswordVisualTransformation() else VisualTransformation.None
            )
            if (password) {
                Box(
                    modifier = Modifier.clip(CircleShape).clickable { revealed = !revealed }.padding(4.dp)
                ) {
                    Icon(
                        imageVector = if (revealed) Ms.VisibilityOff else Ms.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = Stitch.slate,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (trailing != null) trailing()
        }
    }
}

/** Labeled field with canvas-filled rounded box (Add/Edit, modals). */
@Composable
fun StitchLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    container: Color = Stitch.canvas,
    textStyle: TextStyle = StitchType.sans(14.sp, FontWeight.SemiBold),
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    minHeight: Dp = 42.dp,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = StitchType.sans(12.sp, FontWeight.Medium), color = Stitch.slate)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(container)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StitchBasicField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = placeholder,
                style = textStyle,
                singleLine = singleLine,
                enabled = enabled,
                keyboardOptions = keyboardOptions
            )
            if (trailing != null) trailing()
        }
    }
}

/** Select trigger styled as a rounded canvas chip / select from the Stitch forms. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun StitchDropdown(
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    pill: Boolean = true,
    contentColor: Color = Stitch.ink,
    textSize: TextUnit = 12.sp,
    containerColor: Color = Stitch.canvas
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) {
            Text(text = label, style = StitchType.sans(12.sp, FontWeight.Medium), color = Stitch.slate)
        }
        val shape = if (pill) CircleShape else RoundedCornerShape(8.dp)
        Row(
            modifier = Modifier
                .clip(shape)
                .background(containerColor)
                .clickable(enabled = enabled, role = Role.DropdownList, onClick = { expanded = true })
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = StitchType.sans(textSize, FontWeight.SemiBold, tabular = true),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(imageVector = Ms.ExpandMore, contentDescription = null, tint = Stitch.slate, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = Stitch.card,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Stitch.hairline)
        ) {
            options.forEachIndexed { index, option ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(option, style = StitchType.sans(13.sp, FontWeight.Medium), color = Stitch.ink) },
                    onClick = {
                        expanded = false
                        onSelect(index)
                    },
                    trailingIcon = if (option == value) {
                        { Icon(Ms.Check, contentDescription = null, tint = Stitch.emeraldInk, modifier = Modifier.size(18.dp)) }
                    } else null
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Chrome + overlays
// ---------------------------------------------------------------------------

/**
 * Standard screen header. Root tabs use a 24sp Manrope title; stacked screens
 * prepend a 36dp round surface-card back button and render a 22sp title.
 */
@Composable
fun StitchHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backContentDescription: String? = null,
    titleSize: TextUnit = if (onBack != null) 21.sp else 23.sp,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 0.dp)
            .heightIn(min = 52.dp)
            .padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (onBack != null) {
                CircleIconButton(
                    icon = Ms.ArrowBack,
                    contentDescription = backContentDescription,
                    onClick = onBack
                )
            }
            Text(
                text = title,
                style = StitchType.display(titleSize, FontWeight.SemiBold, lineHeight = (titleSize.value * 1.2f).sp, tracking = (-0.25).sp),
                color = Stitch.ink,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = titleSize, stepSize = 0.5.sp),
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = trailing
        )
    }
}

/** Scrollable phone column on the canvas with the Stitch 412dp max width. */
@Composable
fun StitchScreen(
    modifier: Modifier = Modifier,
    applyStatusInset: Boolean = true,
    maxWidth: Dp = 412.dp,
    bottomBar: @Composable BoxScope.() -> Unit = {},
    fab: @Composable BoxScope.() -> Unit = {},
    snackbar: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .then(if (applyStatusInset) Modifier.statusBarsPadding() else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .align(Alignment.TopCenter),
                content = content
            )
            Box(modifier = Modifier.align(Alignment.BottomCenter), content = { fab() })
            Box(modifier = Modifier.align(Alignment.BottomCenter), content = { bottomBar() })
            Box(modifier = Modifier.align(Alignment.BottomCenter), content = { snackbar() })
        }
    }
}

/** Fixed bottom action bar: card/95, top hairline, 16dp side edges, nav-bar inset. */
@Composable
fun StitchBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Stitch.card)
            .then(Modifier)
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Stitch.hairline))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

/** Rounded-24px modal card wrapped in a dimmed scrim `Dialog`. */
@Composable
fun StitchDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 376.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Stitch.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = STITCH_DIALOG_SHADOW.toColor(), spotColor = STITCH_DIALOG_SHADOW.toColor())
                    .clip(RoundedCornerShape(24.dp))
                    .background(Stitch.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )
        }
    }
}

/** Bottom-docked modal sheet (pass review / sort sheets) with grabber and 24dp top corners. */
@Composable
fun StitchSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Stitch.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 412.dp)
                    .shadow(24.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Stitch.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(Stitch.track))
                }
                content()
            }
        }
    }
}

/** Bottom navigation safety spacing for scrollable content inside the shell. */
@Composable
fun Modifier.stitchDockPadding(): Modifier = this.padding(bottom = 108.dp)

/** Empty-state panel card in the Stitch language. */
@Composable
fun StitchEmptyCard(
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    SurfaceCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconMonogram(icon = icon, size = 48.dp, container = Stitch.canvas, content = Stitch.slate, iconSize = 24.dp)
            StitchTitle(text = title, size = 17.sp, maxLines = 2)
            StitchBody(text = body, size = 13.sp, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                StitchButton(label = actionLabel, onClick = onAction, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
            }
        }
    }
}

/** Small helper for wording the payment/auto-pay caption on rows. */
fun autoPayCaption(active: Boolean, cancelled: Boolean): String = when {
    cancelled -> "Cancelled"
    active -> "Auto-pay"
    else -> "Paused"
}
