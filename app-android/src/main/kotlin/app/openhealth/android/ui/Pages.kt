package app.openhealth.android.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import app.openhealth.ui.screens.common.pageEdgeShadow

/**
 * A route whose page carries the edge shadow of `DESIGN.md` §6.9: a soft 32 dp fall-off
 * just outside its leading edge. At rest the shadow lies off screen; while the page
 * slides in or out it is what lifts the page above the one beneath it.
 */
inline fun <reified T : Any> NavGraphBuilder.page(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry ->
        Box(modifier = Modifier.fillMaxSize().pageEdgeShadow()) { content(entry) }
    }
}
