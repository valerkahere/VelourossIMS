package com.example.velourossims.ui.materials

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.velourossims.data.room.MaterialRecord
import com.example.velourossims.ui.components.InventoryForm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
