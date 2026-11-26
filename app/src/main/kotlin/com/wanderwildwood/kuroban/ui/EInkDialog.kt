package com.wanderwildwood.kuroban.ui

import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/**
 * A dialog with no dimmed backdrop. The same file in every app of this shop.
 *
 * The stock scrim is a translucent black over the whole window, which on E Ink is not a
 * shadow but a screenful of dithered grey — it repaints everything behind the dialog and
 * leaves it muddy on the way out. A plain white panel with a black rim reads far better and
 * costs one partial refresh instead of a full one.
 *
 * Material's own `AlertDialog` is wrong here twice over: it animates in, and it sizes itself
 * to its buttons, so a dialog asking a short question and a dialog asking a long one read as
 * two different dialogs. This one is always the same width.
 *
 * MMD has no dialog of its own, which is why this is house rather than library. Everything
 * inside it should still be MMD — `TextMMD` for the words, `OutlinedButtonMMD` for a press.
 */
@Composable
fun EInkDialog(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val view = LocalView.current
        val tallest = panelMaxHeight()
        DarkWindow()
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                window.setDimAmount(0f)
                // Dimming by nothing still counts as dimming: while a dimming window is up,
                // Android turns the status-bar icons white, and on the white bar they vanish.
                window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
            shape = RoundedCornerShape(12.dp),
            // Never taller than the dialog's window. Compose lays the panel out against the whole
            // screen, while Android gives the window the screen less its bars: a long dialog came
            // out taller than its window, and its rim's top and bottom fell outside it. By day they
            // still showed, drawn into the window's shadow margin; in dark mode, which turns only
            // the window itself, they were cut off.
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .heightIn(max = tallest),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp)) {
                // The lists inside run out into this padding, so their scrollbar sits near the rim.
                CompositionLocalProvider(LocalListBleed provides 14.dp) { content() }
            }
        }
    }
}

/**
 * The tallest a dialog's panel may be: the height Android gives a dialog's window, which is the
 * screen less the status and navigation bars (and a cutout).
 */
@Composable
private fun panelMaxHeight(): Dp {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val px = remember(configuration) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.let { m ->
                val bars = m.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
                )
                m.bounds.height() - bars.top - bars.bottom
            }
        } else {
            null
        }
    }
    return if (px != null) with(density) { px.toDp() } else configuration.screenHeightDp.dp
}
