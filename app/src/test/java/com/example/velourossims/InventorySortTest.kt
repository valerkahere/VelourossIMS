package com.example.velourossims

import com.example.velourossims.ui.inventory.InventoryPiece
import com.example.velourossims.ui.inventory.InventorySort
import org.junit.Assert.assertEquals
import org.junit.Test

class InventorySortTest {
    private val newest = InventoryPiece(id = 1, name = "bracelet", stock = 2, createdAt = 30)
    private val oldest = InventoryPiece(id = 2, name = "Pendant", stock = 1, createdAt = 10)
    private val middle = InventoryPiece(id = 3, name = "Anklet", stock = 0, createdAt = 20)
    private val pieces = listOf(middle, newest, oldest)

    @Test
    fun chronologicalOptionsUseCreationTime() {
        assertEquals(listOf(newest, middle, oldest), InventorySort.NEWEST.order(pieces))
        assertEquals(listOf(oldest, middle, newest), InventorySort.OLDEST.order(pieces))
    }

    @Test
    fun nameSortIgnoresCase() {
        assertEquals(listOf(middle, newest, oldest), InventorySort.NAME.order(pieces))
    }
}
