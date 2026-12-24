package com.app.myapplication.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing

/**
 * Layer 2 button styles. Every variant keeps a >=48dp interactive height (no fixed
 * `.height()` that would clip 1.3x text) and the shared 10dp shape.
 */
enum class AppButtonStyle { PRIMARY, TONAL, OUTLINE, TEXT, DANGER }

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
    val minHeight = if (compact) Layout.touchTarget else Layout.primaryControl
    val contentPadding = if (compact) {
        PaddingValues(horizontal = Spacing.md)
    } else {
        ButtonDefaults.ContentPadding
    }
    val interaction = remember { MutableInteractionSource() }
    val clickable = enabled && !loading
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = LocalContentColor.current,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(Spacing.xs))
        } else if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(text = label, textAlign = TextAlign.Center)
    }
    val base = modifier.heightIn(min = minHeight)
    when (style) {
        AppButtonStyle.PRIMARY -> Button(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = RenewalTheme.shapes.shape,
            contentPadding = contentPadding,
            interactionSource = interaction,
            content = content
        )
        AppButtonStyle.TONAL -> FilledTonalButton(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = RenewalTheme.shapes.shape,
            contentPadding = contentPadding,
            interactionSource = interaction,
            content = content
        )
        AppButtonStyle.OUTLINE -> OutlinedButton(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = RenewalTheme.shapes.shape,
            contentPadding = contentPadding,
            interactionSource = interaction,
            content = content
        )
        AppButtonStyle.TEXT -> TextButton(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = RenewalTheme.shapes.shape,
            contentPadding = contentPadding,
            interactionSource = interaction,
            content = content
        )
        AppButtonStyle.DANGER -> Button(
            onClick = onClick,
            modifier = base,
            enabled = clickable,
            shape = RenewalTheme.shapes.shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            ),
            contentPadding = contentPadding,
            interactionSource = interaction,
            content = content
        )
    }
}

enum class AppIconButtonStyle { SOFT, GHOST, PRIMARY, DANGER, TONAL }

/** Icon-only action with a guaranteed 48dp touch target. */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppIconButtonStyle = AppIconButtonStyle.SOFT,
    enabled: Boolean = true
) {
    val target = modifier.size(Layout.touchTarget)
    val glyph: @Composable () -> Unit = {
        Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
    }
    when (style) {
        AppIconButtonStyle.GHOST -> IconButton(
            onClick = onClick,
            modifier = target,
            enabled = enabled,
            content = glyph
        )
        AppIconButtonStyle.PRIMARY -> FilledIconButton(
            onClick = onClick,
            modifier = target,
            enabled = enabled,
            content = glyph
        )
        AppIconButtonStyle.SOFT, AppIconButtonStyle.TONAL -> FilledTonalIconButton(
            onClick = onClick,
            modifier = target,
            enabled = enabled,
            content = glyph
        )
        AppIconButtonStyle.DANGER -> FilledIconButton(
            onClick = onClick,
            modifier = target,
            enabled = enabled,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            ),
            content = glyph
        )
    }
}

/** Material 3 FAB: icon-only by default, extended when a label is supplied. */
@Composable
fun AppFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    label: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    if (label != null) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            shape = RenewalTheme.shapes.shape,
            containerColor = containerColor,
            contentColor = contentColor
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Spacing.xs))
            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            shape = RenewalTheme.shapes.shape,
            containerColor = containerColor,
            contentColor = contentColor
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
        }
    }
}
