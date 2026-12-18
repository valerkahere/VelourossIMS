package com.example.velourossims.ui.inventory

import android.content.res.Configuration
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.velourossims.R
import com.example.velourossims.data.JewelleryWithMaterials
import com.example.velourossims.data.MaterialRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
internal fun InventoryForm(
    title: String,
    onBack: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(bottomBar = bottomBar) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding()
                .verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) TextButton(onClick = onBack) { Text("Back") }
            Text(title, style = MaterialTheme.typography.headlineSmall)
            content()
        }
    }
}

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
        PiecePhoto(draft.photoPath)
    }
    if (confirmDiscard) DiscardDialog(onKeep = { confirmDiscard = false }, onDiscard = onCancel)
}

@Composable
internal fun JewelleryDetails(
    saved: JewelleryWithMaterials,
    onBack: () -> Unit,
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
                Column(Modifier.weight(1f)) { PiecePhoto(piece.photoPath) }
                Column(Modifier.weight(1f)) { PieceDescription(saved) }
            }
        } else {
            PiecePhoto(piece.photoPath)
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

@Composable
internal fun PiecePhoto(
    path: String?,
    modifier: Modifier = Modifier.fillMaxWidth().height(220.dp),
) {
    val image = rememberSavedPhoto(path)
    if (path != null) {
        Box(modifier) {
            if (image != null) {
                Image(
                    image,
                    contentDescription = "Jewellery photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

@Composable
private fun StockField(value: String, onChange: (String) -> Unit, invalid: Boolean, enabled: Boolean) {
    val count = if (value.isBlank()) 0 else value.toIntOrNull()
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            label = { Text("Stock count") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = invalid,
            supportingText = if (invalid) ({ Text("Enter a whole number of 0 or more") }) else null,
            enabled = enabled,
        )
        IconButton(
            onClick = { onChange((checkNotNull(count) - 1).toString()) },
            enabled = enabled && count != null && count > 0,
        ) { Icon(painterResource(R.drawable.ic_do_not_disturb_on), "Decrease stock") }
        IconButton(
            onClick = { onChange((checkNotNull(count) + 1).toString()) },
            enabled = enabled && count != null && count in 0 until Int.MAX_VALUE,
        ) { Icon(painterResource(R.drawable.ic_add_circle), "Increase stock") }
    }
}

@Composable
private fun FormError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun DiscardDialog(onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text("Discard changes?") },
        confirmButton = { TextButton(onClick = onDiscard) { Text("Discard") } },
        dismissButton = { TextButton(onClick = onKeep) { Text("Keep editing") } },
    )
}

@Composable
internal fun MaterialCatalogue(
    materials: List<MaterialRecord>,
    onBack: (() -> Unit)?,
    bottomBar: @Composable () -> Unit,
    onSave: suspend (Long?, String) -> Boolean,
) {
    var showForm by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val open = { material: MaterialRecord? ->
        selectedId = material?.id
        name = material?.name.orEmpty()
        error = null
        showForm = true
    }

    InventoryForm("Materials", onBack, bottomBar) {
        Button(onClick = { open(null) }) { Text("Add material") }
        if (materials.isEmpty()) Text("No materials yet")
        materials.forEach { material ->
            TextButton(onClick = { open(material) }) { Text(material.name) }
        }
    }
    if (showForm) {
        AlertDialog(
            onDismissRequest = { if (!saving) showForm = false },
            title = { Text(if (selectedId == null) "Add material" else "Rename material") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Name") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { message -> { Text(message) } },
                    enabled = !saving,
                )
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    if (name.isBlank()) {
                        error = "Enter a name"
                    } else {
                        saving = true
                        scope.launch(Dispatchers.Main.immediate) {
                            try {
                                if (onSave(selectedId, name)) showForm = false
                                else error = "A material with this name already exists"
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                error = "Could not save material. Try again."
                            } finally {
                                saving = false
                            }
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { showForm = false }) { Text("Cancel") } },
        )
    }
}
