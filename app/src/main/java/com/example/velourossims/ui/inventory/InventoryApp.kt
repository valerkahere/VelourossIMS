package com.example.velourossims.ui.inventory

import android.hardware.Sensor
import androidx.lifecycle.Lifecycle
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private const val INVENTORY = "inventory"
private const val DETAILS = "details"
private const val EDITOR = "editor"
private const val MATERIALS = "materials"
private const val CAMERA = "camera"
private const val PIECE_ID = "pieceId"

@Composable
internal fun InventoryApp(model: InventoryViewModel = viewModel()) {
    val navigation = rememberNavController()
    val records by model.pieces.collectAsStateWithLifecycle()
    val sort by model.sort.collectAsStateWithLifecycle()
    val materials by model.materials.collectAsStateWithLifecycle()
    val draft by model.draft.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val shake = remember { InventoryShakeDetector() }

    NavHost(navigation, startDestination = INVENTORY) {
        composable(INVENTORY) { entry ->
            val addJewellery = {
                model.startEditor()
                navigation.navigate(EDITOR)
            }
            ObserveInventorySensor(Sensor.TYPE_ACCELEROMETER) { event ->
                val (x, y, z) = event.values
                if (entry.lifecycle.currentState == Lifecycle.State.RESUMED &&
                    navigation.currentDestination?.route == INVENTORY &&
                    shake.onReading(x, y, z, event.timestamp)
                ) {
                    addJewellery()
                }
            }
            val cards = remember(records, sort) {
                sort.order(records.orEmpty().map { record ->
                    InventoryPiece(
                        id = record.jewellery.id,
                        name = record.jewellery.name,
                        stock = record.jewellery.stock,
                        createdAt = record.jewellery.createdAt,
                        materials = record.materials.sortedBy { it.nameKey }.map { it.name },
                        photoPath = record.jewellery.photoPath,
                    )
                })
            }
            InventoryScreen(
                pieces = cards,
                sort = sort,
                onSortChange = model::sortBy,
                onOpen = { id -> navigation.navigate("$DETAILS/$id") },
                onAdd = addJewellery,
                onMaterials = { navigation.navigate(MATERIALS) },
                snackbar = snackbar,
            )
        }
        composable(
            "$DETAILS/{$PIECE_ID}",
            arguments = listOf(navArgument(PIECE_ID) { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong(PIECE_ID)
            val piece = records?.firstOrNull { it.jewellery.id == id }
            var wasLoaded by rememberSaveable(id) { mutableStateOf(false) }
            LaunchedEffect(records != null, piece != null) {
                if (piece != null) {
                    wasLoaded = true
                } else if (records != null && wasLoaded) {
                    navigation.popBackStack(INVENTORY, inclusive = false)
                }
            }
            if (piece != null) {
                JewelleryDetails(
                    saved = piece,
                    onBack = { navigation.popBackStack() },
                    onEdit = {
                        model.startEditor(piece)
                        navigation.navigate(EDITOR)
                    },
                    onUpdateStock = { model.updateStock(piece.jewellery.id, it) },
                    onDelete = { model.delete(piece.jewellery.id, piece.jewellery.photoPath) },
                )
            } else {
                InventoryForm("Jewellery Details", onBack = { navigation.popBackStack() }) {}
            }
        }
        composable(EDITOR) {
            val importingPhoto by model.photoImportInProgress.collectAsStateWithLifecycle()
            val photoImportFailed by model.photoImportFailed.collectAsStateWithLifecycle()
            JewelleryEditor(
                draft = draft,
                materials = materials,
                onChange = model::changeDraft,
                hasChanges = model::hasDraftChanges,
                onCancel = {
                    model.discardDraft()
                    navigation.popBackStack()
                },
                onMaterials = { navigation.navigate(MATERIALS) },
                onPhoto = { navigation.navigate(CAMERA) },
                onPickPhoto = model::importGalleryPhoto,
                importingPhoto = importingPhoto,
                photoImportFailed = photoImportFailed,
                onSave = { value ->
                    val savedId = model.save(value)
                    if (value.id == null) {
                        navigation.navigate("$DETAILS/$savedId") {
                            popUpTo(EDITOR) { inclusive = true }
                        }
                    } else {
                        navigation.popBackStack()
                    }
                },
            )
        }
        composable(MATERIALS) {
            MaterialCatalogue(
                materials = materials,
                onBack = { navigation.popBackStack() },
                onSave = { id, name ->
                    if (id == null) model.addMaterial(name) != null else model.renameMaterial(id, name)
                },
            )
        }
        composable(CAMERA) {
            InventoryCamera(
                onCancel = { navigation.popBackStack() },
                onAccept = { path ->
                    model.acceptDraftPhoto(path)
                    navigation.popBackStack()
                },
            )
        }
    }
}
