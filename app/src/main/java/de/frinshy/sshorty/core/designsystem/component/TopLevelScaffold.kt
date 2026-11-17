package de.frinshy.sshorty.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Gutter between the screen edge and screen content. */
val ScreenGutter = 16.dp

/**
 * The large app bar reserves a full row above its title for a navigation icon and actions. The
 * top-level screens have neither, so the bar is shortened to stop that row reading as a gap.
 */
private val CollapsedAppBarHeight = 48.dp
private val ExpandedAppBarHeight = 104.dp

/**
 * Frame shared by the top-level screens: a large collapsing title over a `surfaceContainer`
 * background, which is what lets the brighter grouped list items read as cards.
 *
 * [content] is laid out below the app bar and receives the padding its scrolling content should
 * apply so it can scroll edge to edge beneath the system bars and anything floating over the
 * bottom of the screen.
 *
 * @param bottomBarSpace height covered by app-level chrome floating above the bottom edge.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TopLevelScaffold(
    title: String,
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val containerColor = MaterialTheme.colorScheme.surfaceContainer

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                collapsedHeight = CollapsedAppBarHeight,
                expandedHeight = ExpandedAppBarHeight,
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = containerColor,
                    scrolledContainerColor = containerColor,
                ),
            )
        },
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(snackbarHostState, Modifier.padding(bottom = bottomBarSpace))
            }
        },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            content(
                PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection) + ScreenGutter,
                    top = 8.dp,
                    end = innerPadding.calculateEndPadding(layoutDirection) + ScreenGutter,
                    bottom = innerPadding.calculateBottomPadding() + bottomBarSpace + ScreenGutter,
                )
            )
        }
    }
}
