package app.openhealth.ui.screens.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.openhealth.ui.theme.OhTheme

/**
 * The edge shadow of `DESIGN.md` §6.9: a soft 32 dp fall-off just outside a page's
 * leading edge. At rest it lies off screen; while the page slides in or out it is what
 * lifts the page above the one beneath it.
 */
@Composable
fun Modifier.pageEdgeShadow(): Modifier {
    val shadow = OhTheme.colors.scrim
    val clear = shadow.copy(alpha = 0f)
    val width = OhTheme.space.s8
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return drawBehind {
        val w = width.toPx()
        val start = if (rtl) size.width else -w
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (rtl) listOf(shadow, clear) else listOf(clear, shadow),
                startX = start,
                endX = start + w,
            ),
            topLeft = Offset(start, 0f),
            size = Size(w, size.height),
        )
    }
}
