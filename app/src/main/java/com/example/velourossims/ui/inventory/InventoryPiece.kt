package com.example.velourossims.ui.inventory

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.velourossims.R

internal data class InventoryPiece(
    val id: Long,
    val name: String,
    val stock: Int,
    val createdAt: Long,
    @param:DrawableRes val photo: Int? = null,
    val materials: List<String> = emptyList(),
    val photoPath: String? = null,
)

internal enum class InventorySort(@param:StringRes val label: Int) {
    NEWEST(R.string.inventory_newest),
    OLDEST(R.string.inventory_oldest),
    NAME(R.string.inventory_name);

    fun order(pieces: List<InventoryPiece>): List<InventoryPiece> {
        val comparator = when (this) {
            NEWEST -> compareByDescending<InventoryPiece> { it.createdAt }
            OLDEST -> compareBy<InventoryPiece> { it.createdAt }
            NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        return pieces.sortedWith(comparator.thenBy { it.id })
    }
}
