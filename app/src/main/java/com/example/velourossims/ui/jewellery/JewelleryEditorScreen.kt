package com.example.velourossims.ui.jewellery

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.velourossims.data.room.MaterialRecord
import com.example.velourossims.ui.components.DiscardDialog
import com.example.velourossims.ui.components.FormError
import com.example.velourossims.ui.components.InventoryForm
import com.example.velourossims.ui.components.PiecePhoto
import com.example.velourossims.ui.components.StockField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
internal fun JewelleryEditor(
    draft: JewelleryDraft,
    materials: List<MaterialRecord>,
    onChange: ((JewelleryDraft) -> JewelleryDraft) -> Unit,
    hasChanges: () -> Boolean,
    onCancel: () -> Unit,
    onMaterials: () -> Unit,
    onPhoto: () -> Unit,
    onPickPhoto: (Uri) -> Unit,
    importingPhoto: Boolean,
    photoImportFailed: Boolean,
    loadPhoto: suspend (String) -> Bitmap?,
    onSave: suspend (JewelleryDraft) -> Unit,
) {
    var submitted by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val busy = saving || importingPhoto
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)
    }
    val scope = rememberCoroutineScope()
    val nameError = draft.name.isBlank()
    val stockError = draft.stock.toIntOrNull()?.let { it < 0 } ?: true
    val materialsError = draft.materialIds.isEmpty()
    val back = {
        if (!busy) {
            if (hasChanges()) confirmDiscard = true else onCancel()
        }
    }

    BackHandler(onBack = back)
    InventoryForm(
        title = if (draft.id == null) "Add Jewellery" else "Edit Jewellery",
        onBack = back,
        bottomBar = {
            Surface(modifier = Modifier.navigationBarsPadding().imePadding()) {
                Column {
                    if (saveFailed) {
                        Text(
                            "Could not save jewellery. Try again.",
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(enabled = !busy, onClick = {
                            submitted = true
                            saveFailed = false
                            if (!nameError && !stockError && !materialsError) {
                                saving = true
                                scope.launch(Dispatchers.Main.immediate) {
                                    try {
                                        onSave(draft)
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        Log.e("JewelleryEditor", "Jewellery save failed", failure)
                                        saveFailed = true
                                    } finally {
                                        saving = false
                                    }
                                }
                            }
                        }) { Text("Save") }
                        TextButton(onClick = back, enabled = !busy) { Text("Cancel") }
                    }
                }
            }
        },
    ) {
        OutlinedTextField(
            value = draft.name,
            onValueChange = { name -> onChange { it.copy(name = name) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Name") },
            singleLine = true,
            isError = submitted && nameError,
            supportingText = if (submitted && nameError) ({ Text("Enter a name") }) else null,
            enabled = !busy,
        )
        StockField(draft.stock, { stock -> onChange { it.copy(stock = stock) } }, submitted && stockError, !busy)
        Text("Materials", style = MaterialTheme.typography.titleMedium)
        materials.forEach { material ->
            val selected = material.id in draft.materialIds
            val toggle = {
                onChange {
                    it.copy(materialIds = if (selected) it.materialIds - material.id else it.materialIds + material.id)
                }
            }
            Row(Modifier.fillMaxWidth().clickable(enabled = !busy, onClick = toggle), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = selected, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                Text(material.name)
            }
        }
        if (submitted && materialsError) FormError("Select at least one material")
        TextButton(onClick = onMaterials, enabled = !busy) { Text("Manage materials") }
        Text("Photo", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onPhoto, enabled = !busy) {
                Text(if (draft.photoPath == null) "Take photo" else "Replace photo")
            }
            TextButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !busy,
            ) { Text("Choose from gallery") }
        }
        if (importingPhoto) Text("Importing photo…")
        if (photoImportFailed) FormError("Could not import the photo. Choose an image and try again.")
        PiecePhoto(draft.photoPath, loadPhoto)
    }
    if (confirmDiscard) DiscardDialog(onKeep = { confirmDiscard = false }, onDiscard = onCancel)
}
