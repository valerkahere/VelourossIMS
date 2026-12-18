package com.example.velourossims.ui.jewellery

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.example.velourossims.data.room.JewelleryWithMaterials
import com.example.velourossims.ui.components.DiscardDialog
import com.example.velourossims.ui.components.FormError
import com.example.velourossims.ui.components.InventoryForm
import com.example.velourossims.ui.components.PiecePhoto
import com.example.velourossims.ui.components.StockField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
internal fun JewelleryDetails(
    saved: JewelleryWithMaterials,
    onBack: () -> Unit,
    loadPhoto: suspend (String) -> Bitmap?,
    onEdit: () -> Unit,
    onUpdateStock: suspend (Int) -> Boolean,
    onDelete: suspend () -> Boolean,
) {
    val piece = saved.jewellery
    var quantityEdit by rememberSaveable(piece.id) { mutableStateOf<String?>(null) }
    val quantity = quantityEdit ?: piece.stock.toString()
    val count = quantity.toIntOrNull()
    val changed = quantityEdit != null && count != piece.stock
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val back = {
        if (!busy) {
            if (changed) askDiscard = true else onBack()
        }
    }
    val adjust = { operation: suspend () -> Boolean, failed: String ->
        busy = true
        problem = null
        scope.launch(Dispatchers.Main.immediate) {
            try {
                if (!operation()) problem = failed
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                problem = failed
            } finally {
                busy = false
            }
        }
    }

    BackHandler(onBack = back)
    InventoryForm("Jewellery Details", back) {
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            piece.photoPath != null
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) { PiecePhoto(piece.photoPath, loadPhoto) }
                Column(Modifier.weight(1f)) { PieceDescription(saved) }
            }
        } else {
            PiecePhoto(piece.photoPath, loadPhoto)
            PieceDescription(saved)
        }
        StockField(quantity, { quantityEdit = it }, count == null || count < 0, !busy)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !busy && changed && count != null && count >= 0,
                onClick = {
                    val newCount = checkNotNull(count)
                    adjust(
                        {
                            val updated = onUpdateStock(newCount)
                            if (updated) quantityEdit = null
                            updated
                        },
                        "Could not save stock. Try again.",
                    )
                },
            ) { Text("Save changes") }
            if (changed) TextButton(onClick = { quantityEdit = null }, enabled = !busy) { Text("Cancel") }
        }
        problem?.let { FormError(it) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onEdit, enabled = !busy && !changed) { Text("Edit") }
            TextButton(onClick = { askDelete = true }, enabled = !busy) { Text("Delete") }
        }
    }
    if (askDiscard) DiscardDialog(onKeep = { askDiscard = false }, onDiscard = onBack)
    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("Delete this piece?") },
            text = { Text(piece.name) },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    adjust(onDelete, "Could not delete jewellery. Try again.")
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PieceDescription(saved: JewelleryWithMaterials) {
    Text(saved.jewellery.name, style = MaterialTheme.typography.titleLarge)
    Text("In stock: ${saved.jewellery.stock}")
    Text(saved.materials.sortedBy { it.nameKey }.joinToString(", ") { it.name })
}
