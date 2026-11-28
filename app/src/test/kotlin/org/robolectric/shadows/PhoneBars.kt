// In Robolectric's package on purpose: `SystemUi`, which makes the invented phone reserve room
// for a status bar and a navigation bar, is not public yet (Robolectric 4.18.1: "TODO: Make
// public when we're happy with the implementation/api/behavior"). Once it is, this file moves
// to the shots' own package.
package org.robolectric.shadows

/**
 * Gives the invented phone a status bar and a navigation bar, as room only: nothing is drawn
 * in them. Without this call the screen has neither, and content that keeps clear of the bars
 * (`safeDrawingPadding()`, a `Scaffold`) starts at the very top edge.
 *
 * Call it after the screen's density is set: the heights are turned into pixels here.
 *
 * @param navigationBarDp 24 for the gesture bar, 48 for the bar with three buttons
 */
fun phoneBars(statusBarDp: Int = 24, navigationBarDp: Int = 24) {
    SystemUi.systemUiForDefaultDisplay().setBehavior(
        object : SystemUi.StatusBarBehavior {
            override fun calculateSide(displayId: Int) = SystemUi.SystemBar.Side.TOP
            override fun calculateSize(displayId: Int) = px(statusBarDp)
        },
        object : SystemUi.NavigationBarBehavior {
            override fun calculateSide(displayId: Int) = SystemUi.SystemBar.Side.BOTTOM
            override fun calculateSize(displayId: Int) = px(navigationBarDp)
        },
    )
}

private fun px(dp: Int): Int =
    Math.round(dp * android.content.res.Resources.getSystem().displayMetrics.density)
