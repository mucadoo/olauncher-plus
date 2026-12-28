package app.olauncher.helper

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActionMenuPlacementTest {
    private val viewportTop = 0
    private val viewportBottom = 2000
    private val margin = 24

    @Test
    fun `menu drops below an item near the top`() {
        val placement = placeActionMenuVertically(
            contentHeight = 400,
            anchorTop = 200,
            anchorBottom = 260,
            viewportTop = viewportTop,
            viewportBottom = viewportBottom,
            margin = margin,
        )
        assertEquals(400, placement.height)
        assertEquals(0, placement.verticalOffset)
        assertEquals(false, placement.scrolls)
        assertOnScreen(placement, anchorBottom = 260)
    }

    @Test
    fun `menu opens above an item near the bottom`() {
        val anchorTop = 1840
        val anchorBottom = 1900
        val placement = placeActionMenuVertically(
            contentHeight = 520,
            anchorTop = anchorTop,
            anchorBottom = anchorBottom,
            viewportTop = viewportTop,
            viewportBottom = viewportBottom,
            margin = margin,
        )
        assertEquals(520, placement.height)
        assertEquals(anchorTop - 520 - anchorBottom, placement.verticalOffset)
        assertEquals(false, placement.scrolls)
        assertOnScreen(placement, anchorBottom)
        val top = anchorBottom + placement.verticalOffset
        assertEquals(anchorTop - 520, top)
    }

    @Test
    fun `tall menu stays inside the viewport and scrolls`() {
        val anchorTop = 1700
        val anchorBottom = 1760
        val placement = placeActionMenuVertically(
            contentHeight = 2400,
            anchorTop = anchorTop,
            anchorBottom = anchorBottom,
            viewportTop = viewportTop,
            viewportBottom = viewportBottom,
            margin = margin,
        )
        assertEquals(viewportBottom - viewportTop - margin * 2, placement.height)
        assertTrue(placement.scrolls)
        assertOnScreen(placement, anchorBottom)
    }

    private fun assertOnScreen(placement: ActionMenuPlacement, anchorBottom: Int) {
        val top = anchorBottom + placement.verticalOffset
        val bottom = top + placement.height
        assertTrue(top >= viewportTop + margin)
        assertTrue(bottom <= viewportBottom - margin)
    }
}
