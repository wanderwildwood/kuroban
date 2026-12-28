package com.wanderwildwood.kuroban.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.top_app_bar.TopAppBarDefaultsMMD
import com.mudita.mmd.components.top_app_bar.TopAppBarMMD as LibraryTopAppBar

/**
 * MMD's top bar with the line under it at the 3dp MMD means it to have.
 *
 * The library (1.0.2) hands its `dividerLineHeight` to the divider as a width, so the line comes
 * out at the divider's own 1dp, a third of what Mudita's apps draw. This is the library's bar
 * without its line, and the line at that same height below it. Same name and same parameters:
 * a screen changes its import and nothing else, and changes it back once the library draws 3dp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarMMD(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaultsMMD.TopAppBarExpandedHeight,
    windowInsets: WindowInsets = TopAppBarDefaultsMMD.windowInsets,
    colors: TopAppBarColors = TopAppBarDefaultsMMD.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    dividerColor: Color = TopAppBarDefaultsMMD.dividerColor,
    showDivider: Boolean = true,
) {
    Column {
        LibraryTopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            expandedHeight = expandedHeight,
            windowInsets = windowInsets,
            colors = colors,
            scrollBehavior = scrollBehavior,
            dividerColor = dividerColor,
            showDivider = false,
        )
        if (showDivider) {
            HorizontalDividerMMD(
                thickness = TopAppBarDefaultsMMD.dividerLineHeight,
                color = dividerColor,
            )
        }
    }
}
