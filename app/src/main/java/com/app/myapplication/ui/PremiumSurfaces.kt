package com.app.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import com.app.myapplication.ui.theme.AppCardShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun AmbientBackdrop(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(scheme.background)) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(scheme.primaryContainer.copy(alpha = 0.55f), Color.Transparent),
                    radius = 900f
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(scheme.tertiaryContainer.copy(alpha = 0.35f), Color.Transparent),
                    radius = 700f
                )
            )
        )
        content()
    }
}

@Composable
fun rememberGlassState(): HazeState = rememberHazeState()

@Composable
fun Modifier.glassBar(state: HazeState?): Modifier {
    val surface = MaterialTheme.colorScheme.surface
    return if (state == null) this
    else this.hazeEffect(state = state) {
        blurRadius = 18.dp
        backgroundColor = surface.copy(alpha = 0.72f)
    }
}

@Composable
fun Modifier.clayHero(): Modifier {
    val scheme = MaterialTheme.colorScheme
    return this
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    scheme.primaryContainer,
                    scheme.primaryContainer.copy(alpha = 0.82f)
                )
            ),
            AppCardShapes.hero
        )
        .border(1.dp, scheme.primary.copy(alpha = 0.22f), AppCardShapes.hero)
}

@Composable
fun Modifier.softCard(): Modifier {
    val scheme = MaterialTheme.colorScheme
    return this
        .background(scheme.surface, AppCardShapes.elevated)
        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.elevated)
}

@Composable
fun ShimmerBlock(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.View)
    Box(
        modifier
            .shimmer(shimmer)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmer(shimmerBounds = ShimmerBounds.View)
    Column(
        modifier
            .shimmer(shimmer)
            .background(MaterialTheme.colorScheme.surface, AppCardShapes.elevated)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), AppCardShapes.elevated)
            .padding(18.dp)
    ) {
        Box(Modifier.size(50.dp).background(MaterialTheme.colorScheme.surfaceVariant, AppCardShapes.tile))
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth(0.7f).height(18.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.45f).height(14.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(7.dp)))
    }
}
