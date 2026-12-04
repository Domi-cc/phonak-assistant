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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.min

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
 * @param pageScrolls false for a page that shares out the height between the bars itself (a
 * list that scrolls on its own under tools that stay): the content then gets exactly that
 * room, and nothing in it can take spare height or is faded out at the foot
 */
@Composable
fun LaraScaffold(
    topBar: @Composable () -> Unit,
    menu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    pageScrolls: Boolean = true,
    content: @Composable () -> Unit,
) {
    val ground = MaterialTheme.colorScheme.surface
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Ground(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            topBar()
            if (!pageScrolls) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                    propagateMinConstraints = true,
                ) { content() }
            } else Box(Modifier.weight(1f).fillMaxWidth().fadesAtFoot(ground) { scroll.canScrollForward }) {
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

/**
 * Lets something that scrolls fade into the ground over its last 20 dp for as long as more
 * of it follows below, so that a line or a bracket that is cut there does not look as if it
 * ended there.
 *
 * @param ground the colour behind it: `MaterialTheme.colorScheme.surface`
 * @param moreBelow read while drawing: `{ scroll.canScrollForward }`
 */
fun Modifier.fadesAtFoot(ground: Color, moreBelow: () -> Boolean): Modifier = drawWithCache {
    // never more than there is to fade
    val fade = min(20.dp.toPx(), size.height)
    val brush = Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground), startY = size.height - fade, endY = size.height)
    onDrawWithContent {
        drawContent()
        if (moreBelow()) drawRect(brush, Offset(0f, size.height - fade), Size(size.width, fade))
    }
}
