package com.app.myapplication.ui.design.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shape personality varies by theme family through [AppThemeFamily.cornerScale]:
 * editorial mono is nearly square, cobalt is soft and round, porcelain is crisp.
 */
@Immutable
data class AppShapes(
    val xs: Dp,
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val xl: Dp,
    val xxl: Dp
) {
    val xsShape get() = RoundedCornerShape(xs)
    val smShape get() = RoundedCornerShape(sm)
    val mdShape get() = RoundedCornerShape(md)
    val lgShape get() = RoundedCornerShape(lg)
    val xlShape get() = RoundedCornerShape(xl)
    val xxlShape get() = RoundedCornerShape(xxl)
    val pill get() = RoundedCornerShape(percent = 50)
    val card get() = RoundedCornerShape(lg)
    val hero get() = RoundedCornerShape(xxl)
    val control get() = RoundedCornerShape(md)
    val field get() = RoundedCornerShape(md)
    val sheet get() = RoundedCornerShape(topStart = xxl, topEnd = xxl)
}

fun appShapes(scale: Float): AppShapes {
    fun r(base: Dp): Dp = (base.value * scale).coerceAtLeast(4f).dp
    return AppShapes(
        xs = r(8.dp),
        sm = r(14.dp),
        md = r(18.dp),
        lg = r(24.dp),
        xl = r(30.dp),
        xxl = r(36.dp)
    )
}

val LocalAppShapes = staticCompositionLocalOf { appShapes(1f) }

fun AppShapes.toMaterialShapes(): Shapes = Shapes(
    extraSmall = xsShape,
    small = smShape,
    medium = mdShape,
    large = lgShape,
    extraLarge = xlShape
)
