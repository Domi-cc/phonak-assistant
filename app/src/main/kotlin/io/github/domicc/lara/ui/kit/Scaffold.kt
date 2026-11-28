package io.github.domicc.lara.ui.kit

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * What every screen of the app stands in: the [Ground], the top bar, the page, the menu.
 *
 * The page scrolls when it is longer than the room between the two bars. Where more of it
 * follows below, it fades into the ground over its last 20 dp, so that a text or a bracket
 * that is cut by the menu's line does not look as if it ended there. The page keeps 16 dp
 * free at its foot.
 *
 * The page is a column. One part of it may take the height that is left over on a tall
 * screen: [takesSpare].
 *
 * While the keyboard is open the menu is taken away and the page ends at the keyboard, so
 * that a text field and what stands under it stay in view. (Not seen in a picture: the
 * pictures have no keyboard.)
 *
 * The bars keep clear of the system's bars themselves ([TopBar], [BottomMenu]); the page
 * keeps clear of a camera cut-out at the sides.
 *
 * @param topBar a [TopBar]
 * @param menu a [BottomMenu]
 * @param scroll the caller's, when it has to scroll the page itself or keep the position
 * per place
 */
@Composable
fun LaraScaffold(
    topBar: @Composable () -> Unit,
    menu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    val ground = MaterialTheme.colorScheme.surface
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Ground(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            topBar()
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .drawWithCache {
                        val fade = 20.dp.toPx()
                        val brush = Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground), startY = size.height - fade, endY = size.height)
                        onDrawWithContent {
                            drawContent()
                            if (scroll.canScrollForward) drawRect(brush, Offset(0f, size.height - fade), Size(size.width, fade))
                        }
                    },
            ) {
                // The scrolling passes on the height of this room as the least height of the
                // page: that is what a part marked with takesSpare() grows into.
                Layout(
                    content = content,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = 16.dp),
                    measurePolicy = SpareColumn,
                )
            }
            if (keyboardOpen) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime)) else menu()
        }
    }
}
