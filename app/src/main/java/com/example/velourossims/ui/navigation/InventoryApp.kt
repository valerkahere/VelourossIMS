package com.example.velourossims.ui.navigation

import android.hardware.Sensor
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.velourossims.R
import com.example.velourossims.ui.camera.InventoryCamera
import com.example.velourossims.ui.components.InventoryForm
import com.example.velourossims.ui.inventory.InventoryPiece
import com.example.velourossims.ui.inventory.InventoryScreen
import com.example.velourossims.ui.jewellery.InventoryViewModel
import com.example.velourossims.ui.jewellery.JewelleryDetails
import com.example.velourossims.ui.jewellery.JewelleryEditor
import com.example.velourossims.ui.materials.MaterialCatalogue
import com.example.velourossims.ui.sensors.InventoryShakeDetector
import com.example.velourossims.ui.sensors.ObserveInventorySensor
import com.example.velourossims.ui.settings.InventorySettings

private const val INVENTORY = "inventory"
private const val DETAILS = "details"
private const val EDITOR = "editor"
private const val MATERIALS_ROUTE = "materials"
private const val EDITOR_MATERIALS = "editorMaterials"
private const val SETTINGS_ROUTE = "settings"
private const val CAMERA = "camera"
private const val PIECE_ID = "pieceId"

private enum class InventoryTab(
    val route: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    JEWELLERY(INVENTORY, R.string.inventory_jewellery, R.drawable.ic_diamond),
    MATERIALS(MATERIALS_ROUTE, R.string.inventory_materials, R.drawable.ic_category),
    SETTINGS(SETTINGS_ROUTE, R.string.inventory_settings, R.drawable.ic_settings),
}

@Composable
private fun InventoryNavigationBar(selected: InventoryTab, onSelect: (InventoryTab) -> Unit) {
    val colours = MaterialTheme.colorScheme
    val itemColours = NavigationBarItemDefaults.colors(
        selectedIconColor = colours.onPrimary,
        selectedTextColor = colours.primary,
        indicatorColor = colours.primary,
    )
    NavigationBar {
        InventoryTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { if (tab != selected) onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                colors = itemColours,
            )
        }
    }
}

@Composable
internal fun InventoryApp(model: InventoryViewModel = viewModel()) {
    val navigation = rememberNavController()
    val records by model.pieces.collectAsStateWithLifecycle()
    val sort by model.sort.collectAsStateWithLifecycle()
    val materials by model.materials.collectAsStateWithLifecycle()
    val draft by model.draft.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val shake = remember { InventoryShakeDetector() }
    val showTab: (InventoryTab) -> Unit = { tab ->
        navigation.navigate(tab.route) {
            popUpTo(INVENTORY)
            launchSingleTop = true
        }
    }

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
                snackbar = snackbar,
                loadPhoto = model::loadPhoto,
                bottomBar = { InventoryNavigationBar(InventoryTab.JEWELLERY, showTab) },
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
                    loadPhoto = model::loadPhoto,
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
                onMaterials = { navigation.navigate(EDITOR_MATERIALS) },
                onPhoto = { navigation.navigate(CAMERA) },
                onPickPhoto = model::importGalleryPhoto,
                importingPhoto = importingPhoto,
                photoImportFailed = photoImportFailed,
                loadPhoto = model::loadPhoto,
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
        listOf(MATERIALS_ROUTE, EDITOR_MATERIALS).forEach { route ->
            composable(route) {
                val fromEditor = route == EDITOR_MATERIALS
                MaterialCatalogue(
                    materials = materials,
                    onBack = if (fromEditor) ({ navigation.popBackStack() }) else null,
                    bottomBar = {
                        if (!fromEditor) InventoryNavigationBar(InventoryTab.MATERIALS, showTab)
                    },
                    onSave = model::saveMaterial,
                )
            }
        }
        composable(SETTINGS_ROUTE) {
            val theme by model.theme.collectAsStateWithLifecycle()
            InventorySettings(
                theme = theme,
                onThemeChange = model::selectTheme,
                bottomBar = { InventoryNavigationBar(InventoryTab.SETTINGS, showTab) },
            )
        }
        composable(CAMERA) {
            InventoryCamera(
                createPhoto = model::createCameraPhoto,
                discardPhoto = model::discardPhoto,
                loadPhoto = model::loadPhoto,
                onCancel = { navigation.popBackStack() },
                onAccept = { path ->
                    model.acceptDraftPhoto(path)
                    navigation.popBackStack()
                },
            )
        }
    }
}
