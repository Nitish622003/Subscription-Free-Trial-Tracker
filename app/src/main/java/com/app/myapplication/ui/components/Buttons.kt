package com.app.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType

/**
 * Layer 2 button styles re-skinned to the Stitch pills: full-radius, 48dp minimum
 * touch height, emerald primary, emerald-pill tonal, hairline outline and crimson pill
 * danger. Typography is Manrope bold at 14sp.
 */
enum class AppButtonStyle { PRIMARY, TONAL, OUTLINE, TEXT, DANGER, OBSIDIAN, CANVAS }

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
    val minHeight = if (compact) Layout.touchTarget else 48.dp
    val contentPadding = if (compact) {
        PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    } else {
        PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    }
    val clickable = enabled && !loading
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = LocalContentColor.current,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            textAlign = TextAlign.Center,
            style = StitchType.sans(
                size = if (compact) 13.sp else 13.5.sp,
                weight = FontWeight.SemiBold,
                lineHeight = 18.sp
            ),
            maxLines = 1
        )
    }
    val base = modifier.heightIn(min = minHeight)
    when (style) {
        AppButtonStyle.PRIMARY -> Button(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Stitch.emeraldSolid,
                contentColor = Stitch.onEmeraldSolid,
                disabledContainerColor = Stitch.emeraldSolid.copy(alpha = 0.4f),
                disabledContentColor = Stitch.onEmeraldSolid
            ),
            contentPadding = contentPadding,
            content = content
        )
        AppButtonStyle.TONAL -> FilledTonalButton(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = Stitch.emeraldPill,
                contentColor = Stitch.onEmeraldPill
            ),
            contentPadding = contentPadding,
            content = content
        )
        AppButtonStyle.OUTLINE -> OutlinedButton(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Stitch.ink),
            contentPadding = contentPadding,
            content = content
        )
        AppButtonStyle.TEXT -> TextButton(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.textButtonColors(contentColor = Stitch.emeraldInk),
            contentPadding = contentPadding,
            content = content
        )
        AppButtonStyle.DANGER -> Button(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Stitch.crimsonPill,
                contentColor = Stitch.crimsonInk
            ),
            contentPadding = contentPadding,
            content = content
        )
        AppButtonStyle.OBSIDIAN -> Button(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Stitch.obsidian,
                contentColor = Stitch.onObsidian,
                disabledContainerColor = Stitch.obsidian.copy(alpha = 0.4f),
                disabledContentColor = Stitch.onObsidian.copy(alpha = 0.6f)
            ),
            contentPadding = contentPadding,
            content = content
        )
        AppButtonStyle.CANVAS -> Button(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Stitch.canvas,
                contentColor = Stitch.ink
            ),
            contentPadding = contentPadding,
            content = content
        )
    }
}

enum class AppIconButtonStyle { SOFT, GHOST, PRIMARY, DANGER, TONAL, NEUTRAL }

/** Round icon-only action; Styles map onto Stitch round card / canvas / emerald-pill tiles. */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppIconButtonStyle = AppIconButtonStyle.SOFT,
    enabled: Boolean = true
) {
    val container = when (style) {
        AppIconButtonStyle.SOFT -> Stitch.card
        AppIconButtonStyle.GHOST, AppIconButtonStyle.TONAL -> Color.Transparent
        AppIconButtonStyle.PRIMARY -> Stitch.emeraldPill
        AppIconButtonStyle.NEUTRAL -> Stitch.canvas
        AppIconButtonStyle.DANGER -> Stitch.crimsonPill
    }
    val content = when (style) {
        AppIconButtonStyle.PRIMARY -> Stitch.onEmeraldPill
        AppIconButtonStyle.DANGER -> Stitch.crimsonInk
        AppIconButtonStyle.SOFT, AppIconButtonStyle.GHOST, AppIconButtonStyle.TONAL,
        AppIconButtonStyle.NEUTRAL -> Stitch.ink
    }
    Box(
        modifier = modifier
            .size(Layout.touchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(container)
                .then(
                    if (style == AppIconButtonStyle.SOFT) Modifier.border(1.dp, Stitch.hairline, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(20.dp))
        }
    }
}

/** Flagship FAB: 56dp emerald rounded-16 tile with white glyph; extended when labelled. */
@Composable
fun AppFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    label: String? = null,
    compact: Boolean = false,
    containerColor: Color = Stitch.emeraldSolid,
    contentColor: Color = Stitch.onEmeraldSolid
) {
    if (label != null) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            shape = RenewalTheme.shapes.fabShape,
            containerColor = containerColor,
            contentColor = contentColor
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = label, maxLines = 1)
        }
    } else {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.size(56.dp),
            shape = RenewalTheme.shapes.fabShape,
            containerColor = containerColor,
            contentColor = contentColor
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(26.dp))
        }
    }
}
