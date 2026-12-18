package com.example.velourossims.ui.inventory

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.velourossims.R
import kotlinx.coroutines.launch

// Titles and images come from the Velouross website's frontend/src/data/gallery.json.
// Material labels, stock and creation order are demo values. The Pearl Earring has no photo.
private val samplePieces = listOf(
    InventoryPiece(
        id = 0,
        name = "Jadeite Pearl Necklace",
        stock = 2,
        createdAt = 4,
        photo = R.drawable.sample_jadeite_pearl,
        materials = listOf("Pearl", "Moonstone", "Jadeite", "Sterling silver"),
    ),
    InventoryPiece(id = 2, name = "Pearl Earring", stock = 0, createdAt = 3, materials = listOf("Pearl")),
    InventoryPiece(
        id = 6,
        name = "Lapis Lazuli Necklace",
        stock = 1,
        createdAt = 2,
        photo = R.drawable.sample_lapis_lazuli,
        materials = listOf("Lapis lazuli", "Sterling silver"),
    ),
    InventoryPiece(
        id = 8,
        name = "Moonstone Bracelet",
        stock = 3,
        createdAt = 1,
        photo = R.drawable.sample_moonstone_bracelet,
        materials = listOf("Moonstone"),
    ),
)

@Composable
internal fun InventorySample(showEmptyInventory: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var sort by rememberSaveable { mutableStateOf(InventorySort.NEWEST) }
    val pieces = remember(showEmptyInventory, sort) {
        if (showEmptyInventory) emptyList() else sort.order(samplePieces)
    }

    fun showSampleMessage() {
        if (snackbar.currentSnackbarData != null) return
        scope.launch { snackbar.showSnackbar(context.getString(R.string.inventory_sample_message)) }
    }

    InventoryScreen(
        pieces = pieces,
        sort = sort,
        onSortChange = { sort = it },
        onOpen = { showSampleMessage() },
        onAdd = ::showSampleMessage,
        onMaterials = ::showSampleMessage,
        snackbar = snackbar,
    )
}
