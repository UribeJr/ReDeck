package org.redeck

import org.junit.Assert.*
import org.junit.Test

class LibraryTest {
    private val a = Installed("a", "Alpine", true, 2)
    private val b = Installed("b", "Beta", false, 3)
    private val c = Installed("c", "Crater", true, 1)

    @Test fun savedThemesSurviveTheRetroRename() {
        assertEquals(ShelfTheme.Retro, ShelfTheme.fromStored("Porcelain"))
        for (theme in ShelfTheme.entries) assertEquals(theme, ShelfTheme.fromStored(theme.name))
        assertEquals(ShelfTheme.Graphite, ShelfTheme.fromStored(null))
        assertEquals(ShelfTheme.Graphite, ShelfTheme.fromStored("unknown"))
    }

    @Test fun manualChoicesOverrideClassificationAndSurviveRescan() {
        val saved = listOf(Customization("a", included = false), Customization("b", included = true),
            Customization("gone", included = true, favorite = true))
        val apps = reconcile(listOf(a, b, b, c), saved)
        assertEquals(3, apps.size)
        assertEquals(listOf("b", "c"), apps.shelf(Shelf.All, Order.Title).map { it.id })
        assertTrue(apps.shelf(Shelf.Favorites, Order.Title).isEmpty())
        assertTrue(reconcile(listOf(b), saved).single().visible)
    }

    @Test fun sortingAndFiltersRespectRenamesAndLaunchTime() {
        val games = reconcile(listOf(a,b,c), listOf(
            Customization("a", name = "Zen", played = 20),
            Customization("b", included = true, favorite = true),
            Customization("c", played = 10)))
        assertEquals(listOf("b","c","a"), games.shelf(Shelf.All, Order.Title).map { it.id })
        assertEquals(listOf("a","c"), games.shelf(Shelf.Recent, Order.Title).map { it.id })
        assertEquals(listOf("b","a","c"), games.shelf(Shelf.All, Order.Installed).map { it.id })
        assertEquals("b", games.shelf(Shelf.Favorites, Order.Played).single().id)
    }

    @Test fun stickIgnoresDriftAndUsesDominantAxis() {
        assertNull(direction(-.22f, .18f))
        assertEquals(Press.Up, direction(.55f, -.7f))
        assertEquals(Press.Right, direction(.95f, .75f))
    }
}
