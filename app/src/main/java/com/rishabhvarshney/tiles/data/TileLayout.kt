package com.rishabhvarshney.tiles.data

/** The most columns the grid can have (Small tiles). The Tile size setting picks 2, 3 or 4. */
const val GRID_COLUMNS = 4

/** A short board may stretch its rows up to this multiple of the cell width to fill the screen. */
const val MAX_ROW_STRETCH = 1.5f

/**
 * Height of one grid row, in dp.
 * Rows are square, unless the board is shorter than the screen. Then they stretch to fill
 * [availableDp], up to [MAX_ROW_STRETCH] times the width. A board taller than the screen
 * keeps square rows and scrolls.
 */
fun rowHeightDp(cellWidthDp: Float, gapDp: Float, rowCount: Int, availableDp: Float): Float {
    if (rowCount == 0) return cellWidthDp
    val fill = (availableDp - (rowCount - 1) * gapDp) / rowCount
    return fill.coerceIn(cellWidthDp, cellWidthDp * MAX_ROW_STRETCH)
}

/** A tile at a grid cell. The top-left cell is (row 0, col 0). */
data class Placement(val tile: Tile, val col: Int, val row: Int)

data class TileLayout(val placements: List<Placement>, val rowCount: Int)

/**
 * Places tiles in list order, first-fit, into a grid of [columns] columns.
 * A tile goes in the first free spot that fits its size, scanning left to right, top to bottom.
 * Order in the list is the order the user sees, so reordering is a list move.
 */
fun layoutTiles(tiles: List<Tile>, columns: Int = GRID_COLUMNS): TileLayout {
    val taken = HashSet<Pair<Int, Int>>() // (row, col)
    val placements = mutableListOf<Placement>()
    var rowCount = 0

    for (tile in tiles) {
        val cols = tile.size.cols
        val rows = tile.size.rows
        var spot: Pair<Int, Int>? = null
        var row = 0
        while (spot == null) {
            for (col in 0..(columns - cols)) {
                if (fits(taken, row, col, cols, rows)) {
                    spot = row to col
                    break
                }
            }
            row++
        }

        val (r, c) = spot
        for (dr in 0 until rows) for (dc in 0 until cols) taken.add((r + dr) to (c + dc))
        placements += Placement(tile, col = c, row = r)
        rowCount = maxOf(rowCount, r + rows)
    }

    return TileLayout(placements, rowCount)
}

private fun fits(taken: Set<Pair<Int, Int>>, row: Int, col: Int, cols: Int, rows: Int): Boolean {
    for (dr in 0 until rows) for (dc in 0 until cols) {
        if (taken.contains((row + dr) to (col + dc))) return false
    }
    return true
}

/** Returns a copy with the item at [from] moved to index [to]. */
fun List<Tile>.moved(from: Int, to: Int): List<Tile> {
    val result = toMutableList()
    val item = result.removeAt(from)
    result.add(to, item)
    return result
}
