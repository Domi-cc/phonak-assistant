package io.github.domicc.lara.shots

import androidx.compose.runtime.saveable.SaverScope
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.ui.DebugTab
import io.github.domicc.lara.ui.Where
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app's navigation is one value and two rules, written by hand. This is their test: where
 * the menu and the back gesture lead, and that the value comes back as it was saved.
 */
class WhereTest {

    @Test
    fun `the app starts on the start screen, and back leaves it from there`() {
        val where = Where()
        assertEquals(Place.LARA, where.place)
        assertFalse(where.canGoBack)
    }

    @Test
    fun `back leads from a place to the start screen`() {
        val where = Where()
        where.go(Place.DEBUG)
        assertTrue(where.canGoBack)
        where.back()
        assertEquals(Place.LARA, where.place)
        assertFalse(where.canGoBack)
    }

    @Test
    fun `back leads from the page Shelly to Einstellungen, then to the start screen`() {
        val where = Where()
        where.openShellyPage()
        assertEquals(Place.EINSTELLUNGEN, where.place)
        assertTrue(where.shellyPage)
        where.back()
        assertEquals(Place.EINSTELLUNGEN, where.place)
        assertFalse(where.shellyPage)
        where.back()
        assertEquals(Place.LARA, where.place)
    }

    @Test
    fun `a tap in the menu leads to the place itself, not to a page that was open on it`() {
        val where = Where()
        where.openShellyPage()
        where.go(Place.ANSAGEN)
        where.go(Place.EINSTELLUNGEN)
        assertFalse(where.shellyPage)
    }

    @Test
    fun `the tab of Debug is kept while the owner is somewhere else`() {
        val where = Where()
        where.go(Place.DEBUG)
        where.debugTab = DebugTab.PROTOKOLL
        where.go(Place.LARA)
        where.go(Place.DEBUG)
        assertEquals(DebugTab.PROTOKOLL, where.debugTab)
    }

    @Test
    fun `the value comes back as it was saved`() {
        val where = Where()
        where.openShellyPage()
        where.debugTab = DebugTab.ZAEHLER
        val saved = with(Where.Saver) { SaverScope { true }.save(where) }!!
        val back = Where.Saver.restore(saved)!!
        assertEquals(Place.EINSTELLUNGEN, back.place)
        assertTrue(back.shellyPage)
        assertEquals(DebugTab.ZAEHLER, back.debugTab)
    }
}
