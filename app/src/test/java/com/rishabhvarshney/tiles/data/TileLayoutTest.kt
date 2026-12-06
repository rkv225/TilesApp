package com.rishabhvarshney.tiles.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TileLayoutTest {

    private fun small(id: String) = Tile(id, TileKind.APP, id, TileSize.SMALL, 0)
    private fun wide(id: String) = Tile(id, TileKind.APP, id, TileSize.WIDE, 0)
    private fun large(id: String) = Tile(id, TileKind.APP, id, TileSize.LARGE, 0)

    private fun TileLayout.posOf(id: String): Pair<Int, Int>? =
        placements.firstOrNull { it.tile.id == id }?.let { it.row to it.col }

    @Test
    fun fourSmallTilesFillTheFirstRow() {
        val layout = layoutTiles(listOf(small("a"), small("b"), small("c"), small("d")))
        assertEquals(listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), layout.placements.map { it.row to it.col })
        assertEquals(1, layout.rowCount)
    }

    @Test
    fun fifthSmallTileStartsTheSecondRow() {
        val layout = layoutTiles(List(5) { small("t$it") })
        assertEquals(1 to 0, layout.posOf("t4"))
        assertEquals(2, layout.rowCount)
    }

    @Test
    fun wideTileTakesTwoColumns() {
        val layout = layoutTiles(listOf(wide("w"), small("s")))
        assertEquals(0 to 0, layout.posOf("w"))
        assertEquals(0 to 2, layout.posOf("s"))
    }

    @Test
    fun wideTileWrapsWhenItDoesNotFit() {
        // Three small tiles leave one column free, so the wide tile moves to the next row.
        val layout = layoutTiles(listOf(small("a"), small("b"), small("c"), wide("w")))
        assertEquals(1 to 0, layout.posOf("w"))
    }

    @Test
    fun largeTileTakesTwoRowsAndTwoColumns() {
        // The large tile covers rows 0-1, columns 0-1. The small tiles use the free columns 2-3.
        val layout = layoutTiles(listOf(large("l"), small("a"), small("b"), small("c")))
        assertEquals(0 to 0, layout.posOf("l"))
        assertEquals(0 to 2, layout.posOf("a"))
        assertEquals(0 to 3, layout.posOf("b"))
        assertEquals(1 to 2, layout.posOf("c"))
        assertEquals(2, layout.rowCount)
    }

    @Test
    fun wideTileSlotsIntoTheNextFreeColumns() {
        // a takes column 0, so w (2 wide) fits at columns 1-2 of row 0, and b gets column 3.
        val layout = layoutTiles(listOf(small("a"), wide("w"), small("b")))
        assertEquals(0 to 0, layout.posOf("a"))
        assertEquals(0 to 1, layout.posOf("w"))
        assertEquals(0 to 3, layout.posOf("b"))
    }

    @Test
    fun noTwoTilesOverlap() {
        val tiles = listOf(large("l"), wide("w1"), small("s1"), wide("w2"), small("s2"), small("s3"), large("l2"))
        val layout = layoutTiles(tiles)
        val cells = HashSet<Pair<Int, Int>>()
        for (p in layout.placements) {
            for (dr in 0 until p.tile.size.rows) for (dc in 0 until p.tile.size.cols) {
                assertEquals("overlap at ${p.row + dr},${p.col + dc}", true, cells.add((p.row + dr) to (p.col + dc)))
                assertEquals(true, p.col + dc < GRID_COLUMNS)
            }
        }
    }

    @Test
    fun wideTileFillsARowInATwoColumnGrid() {
        val layout = layoutTiles(listOf(wide("w"), small("a"), small("b")), columns = 2)
        assertEquals(0 to 0, layout.posOf("w"))
        assertEquals(1 to 0, layout.posOf("a"))
        assertEquals(1 to 1, layout.posOf("b"))
        assertEquals(2, layout.rowCount)
    }

    @Test
    fun shortBoardStretchesRowsToFillTheHeight() {
        // 2 rows, 4dp gap, 300dp free: (300 - 4) / 2 = 148dp per row, within the 150dp cap.
        assertEquals(148f, rowHeightDp(cellWidthDp = 100f, gapDp = 4f, rowCount = 2, availableDp = 300f), 0.01f)
    }

    @Test
    fun rowStretchIsCapped() {
        assertEquals(150f, rowHeightDp(100f, 4f, rowCount = 1, availableDp = 800f), 0.01f)
    }

    @Test
    fun tallBoardKeepsSquareRowsAndScrolls() {
        assertEquals(100f, rowHeightDp(100f, 4f, rowCount = 10, availableDp = 300f), 0.01f)
    }

    @Test
    fun emptyBoardHasSquareRows() {
        assertEquals(100f, rowHeightDp(100f, 4f, rowCount = 0, availableDp = 300f), 0.01f)
    }

    @Test
    fun emptyListHasNoRows() {
        val layout = layoutTiles(emptyList())
        assertEquals(0, layout.rowCount)
        assertNull(layout.posOf("anything"))
    }

    @Test
    fun movedReordersTheList() {
        val list = listOf(small("a"), small("b"), small("c"))
        assertEquals(listOf("b", "c", "a"), list.moved(0, 2).map { it.id })
        assertEquals(listOf("c", "a", "b"), list.moved(2, 0).map { it.id })
    }

    @Test
    fun nextSizeWrapsAroundAllowedSizes() {
        val appSizes = listOf(TileSize.SMALL, TileSize.WIDE, TileSize.LARGE)
        assertEquals(TileSize.WIDE, TileSize.SMALL.next(appSizes))
        assertEquals(TileSize.LARGE, TileSize.WIDE.next(appSizes))
        assertEquals(TileSize.SMALL, TileSize.LARGE.next(appSizes))
    }
}
