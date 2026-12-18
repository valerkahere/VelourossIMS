package com.example.velourossims

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.velourossims.data.InventoryPreferences
import com.example.velourossims.data.photos.InventoryPhotoStorage
import com.example.velourossims.data.room.InventoryDatabase
import com.example.velourossims.data.room.InventoryRepository
import com.example.velourossims.ui.inventory.InventorySort
import com.example.velourossims.ui.jewellery.InventoryViewModel
import com.example.velourossims.ui.navigation.InventoryApp
import com.example.velourossims.ui.settings.InventoryTheme
import com.example.velourossims.ui.theme.VelourossIMSTheme
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryFlowTest {
    @get:Rule val compose = createComposeRule()

    private val application = InstrumentationRegistry.getInstrumentation().targetContext
        .applicationContext as Application
    private val preferencesName = "inventory-flow-test-${UUID.randomUUID()}"
    private val preferences = application.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)

    @After
    fun removeTestPreferences() {
        application.deleteSharedPreferences(preferencesName)
    }

    @Test
    fun validSaveOpensDetailsAndDeletionReturnsToInventory() {
        val database = newDatabase()
        val material = "Moonstone"
        val piece = "Moonstone bracelet"
        runBlocking {
            val repository = InventoryRepository(database)
            checkNotNull(repository.addMaterial(material))
            repeat(40) { checkNotNull(repository.addMaterial("Test material ${it + 1}")) }
        }
        compose.setContent {
            val model = viewModel<InventoryViewModel> {
                newModel(database)
            }
            VelourossIMSTheme { InventoryApp(model) }
        }

        compose.onNodeWithText("Add Jewellery").performClick()
        compose.onNodeWithText("Save").assertIsDisplayed().performClick()
        compose.onNodeWithText("Enter a name").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Select at least one material").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Name").performScrollTo().performTextInput(piece)
        compose.onNodeWithText("Stock count").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Decrease stock").assertIsNotEnabled()
        repeat(2) { compose.onNodeWithContentDescription("Increase stock").performClick() }
        compose.onNodeWithText(material).activate()
        compose.onNodeWithText("Save").assertIsDisplayed().performClick()
        awaitText("In stock: 2")
        compose.onNodeWithText("Jewellery Details").assertIsDisplayed()
        compose.onNodeWithText(piece).assertIsDisplayed()
        compose.onNodeWithText("In stock: 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase stock").performScrollTo().performClick()
        compose.onNodeWithText("Save changes").performScrollTo().performClick()
        awaitText("In stock: 3")
        compose.onNodeWithText("Edit").performScrollTo().performClick()
        repeat(2) { compose.onNodeWithContentDescription("Decrease stock").performScrollTo().performClick() }
        compose.onNodeWithText("Save").assertIsDisplayed().performClick()
        awaitText("In stock: 1")
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onNodeWithText("Delete this piece?").assertIsDisplayed()
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(application.getString(R.string.inventory_empty))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun cameraSavesAndReplacesPhotoOnlyWhenEditorIsSaved() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
            application.packageName,
            Manifest.permission.CAMERA,
        )
        val dbName = "inventory-camera-test-${UUID.randomUUID()}.db"
        val database = Room.databaseBuilder(application, InventoryDatabase::class.java, dbName).build()
        val cleanupPaths = mutableListOf<String>()
        val repository = InventoryRepository(database)
        val pieceName = "Camera test bracelet"
        val id = runBlocking {
            val material = checkNotNull(repository.addMaterial("Pearl"))
            repository.saveJewellery(null, pieceName, 1, setOf(material), null)
        }
        compose.setContent {
            val model = viewModel<InventoryViewModel> {
                newModel(database, InventoryPhotoStorage(application) { cleanupPaths.add(it) })
            }
            VelourossIMSTheme { InventoryApp(model) }
        }

        fun takePhoto() {
            val capture = hasText("Take photo") and hasClickAction() and isEnabled()
            compose.waitUntil(20_000) { compose.onAllNodes(capture).fetchSemanticsNodes().isNotEmpty() }
            compose.onNode(capture).assertIsDisplayed().performClick()
            awaitText("Use photo")
        }

        fun savedPhoto() = runBlocking {
            val reopened = Room.databaseBuilder(application, InventoryDatabase::class.java, dbName).build()
            try {
                InventoryRepository(reopened).observeJewellery(id).first()?.jewellery?.photoPath
            } finally {
                reopened.close()
            }
        }

        val savedFiles = mutableListOf<File>()
        try {
            awaitText(pieceName)
            compose.onNodeWithText(pieceName).performClick()
            awaitText("Edit")
            compose.onNodeWithText("Edit").performScrollTo().performClick()
            compose.onNodeWithText("Take photo").performScrollTo().performClick()
            takePhoto()
            compose.onNodeWithText("Retake").assertIsDisplayed().performClick()
            takePhoto()
            compose.onNodeWithText("Use photo").assertIsDisplayed().performClick()
            assertEquals(null, savedPhoto())
            compose.onNodeWithText("Save").performClick()
            awaitText("Edit")
            val original = checkNotNull(savedPhoto())
            savedFiles.add(File(original))
            check(File(original).length() > 0)

            compose.onNodeWithText("Edit").performScrollTo().performClick()
            compose.onNodeWithText("Replace photo").performScrollTo().performClick()
            takePhoto()
            compose.onNodeWithText("Cancel").assertIsDisplayed().performClick()
            awaitText("Replace photo")
            assertEquals(original, savedPhoto())
            compose.onNodeWithText("Replace photo").performScrollTo().performClick()
            takePhoto()
            compose.onNodeWithText("Use photo").assertIsDisplayed().performClick()
            assertEquals(original, savedPhoto())
            assertEquals(emptyList<String>(), cleanupPaths)
            compose.onNodeWithText("Save").performClick()
            awaitText("Edit")
            val replacement = checkNotNull(savedPhoto())
            savedFiles.add(File(replacement))
            check(replacement != original && File(replacement).length() > 0)
            val photoDescription = "Jewellery photo"
            compose.waitUntil(10_000) {
                compose.onAllNodesWithContentDescription(photoDescription, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription(photoDescription, useUnmergedTree = true)
                .performScrollTo().assertIsDisplayed()
            assertEquals(listOf(original), cleanupPaths)
        } finally {
            savedFiles.forEach { it.delete() }
            application.deleteDatabase(dbName)
        }
    }

    @Test
    fun navigationTabsAndContextualMaterialsKeepTheEditorDraft() {
        val database = newDatabase()
        val draftName = "Unsaved bracelet"
        compose.setContent {
            val model = viewModel<InventoryViewModel> {
                newModel(database)
            }
            VelourossIMSTheme { InventoryApp(model) }
        }

        fun tab(label: Int) = compose.onNode(hasText(application.getString(label)) and hasClickAction())

        tab(R.string.inventory_jewellery).assertIsSelected()
        tab(R.string.inventory_settings).performClick()
        compose.onNodeWithText(application.getString(R.string.inventory_appearance)).assertIsDisplayed()
        compose.onNodeWithText(application.getString(R.string.inventory_theme_system)).assertIsSelected()
        compose.onNodeWithText(application.getString(R.string.inventory_theme_dark))
            .performClick().assertIsSelected()
        tab(R.string.inventory_settings).assertIsSelected()
        tab(R.string.inventory_materials).performClick()
        compose.onNodeWithText("Add material").assertIsDisplayed()
        tab(R.string.inventory_jewellery).performClick()

        compose.onNodeWithText(application.getString(R.string.inventory_add)).performClick()
        compose.onNodeWithText("Name").performTextInput(draftName)
        compose.onNodeWithText("Manage materials").performScrollTo().performClick()
        compose.onNodeWithText("Add material").assertIsDisplayed()
        tab(R.string.inventory_settings).assertDoesNotExist()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText(draftName).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun sortAndThemePreferencesAreReadByNewViewModel() {
        val originalStore = ViewModelStore()
        val reopenedStore = ViewModelStore()
        val factory = viewModelFactory {
            initializer { newModel(newDatabase()) }
        }
        try {
            val original = ViewModelProvider.create(originalStore, factory)[InventoryViewModel::class]
            original.sortBy(InventorySort.OLDEST)
            original.selectTheme(InventoryTheme.DARK)
            val reopened = ViewModelProvider.create(reopenedStore, factory)[InventoryViewModel::class]
            assertEquals(InventorySort.OLDEST, reopened.sort.value)
            assertEquals(InventoryTheme.DARK, reopened.theme.value)
        } finally {
            originalStore.clear()
            reopenedStore.clear()
        }
    }

    private fun newModel(
        database: InventoryDatabase,
        photos: InventoryPhotoStorage = InventoryPhotoStorage(application),
    ) = InventoryViewModel(application, InventoryRepository(database), InventoryPreferences(preferences), photos)

    private fun newDatabase() =
        Room.inMemoryDatabaseBuilder(application, InventoryDatabase::class.java).build()

    private fun SemanticsNodeInteraction.activate() {
        performScrollTo().performSemanticsAction(SemanticsActions.OnClick) { click ->
            check(click())
        }
    }

    private fun awaitText(text: String) {
        try {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            throw AssertionError(compose.onRoot().printToString(), failure)
        }
    }
}
