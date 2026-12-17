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

private val samplePieces = listOf(
    InventoryPiece(1, "Onyx Crescent", 2, 4, R.drawable.sample_onyx),
    InventoryPiece(2, "Pearl Studs", 0, 3),
    InventoryPiece(3, "Sea Glass Heart", 1, 2, R.drawable.sample_sea_glass),
    InventoryPiece(4, "Silver Loop Ring", 3, 1),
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
