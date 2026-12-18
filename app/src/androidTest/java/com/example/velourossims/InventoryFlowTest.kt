package com.example.velourossims

import android.app.Application
import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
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
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.velourossims.data.InventoryDatabase
import com.example.velourossims.data.InventoryRepository
import com.example.velourossims.ui.inventory.InventoryApp
import com.example.velourossims.ui.inventory.InventorySort
import com.example.velourossims.ui.inventory.InventoryViewModel
import com.example.velourossims.ui.theme.VelourossIMSTheme
import java.util.UUID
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
                InventoryViewModel(application, database, preferences)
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
        compose.onNodeWithText("Edit").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Decrease stock").performScrollTo().performClick()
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
    fun sortPreferenceIsReadByNewViewModel() {
        val originalStore = ViewModelStore()
        val reopenedStore = ViewModelStore()
        val factory = viewModelFactory {
            initializer { InventoryViewModel(application, newDatabase(), preferences) }
        }
        try {
            val original = ViewModelProvider.create(originalStore, factory)[InventoryViewModel::class]
            original.sortBy(InventorySort.OLDEST)
            val reopened = ViewModelProvider.create(reopenedStore, factory)[InventoryViewModel::class]
            assertEquals(InventorySort.OLDEST, reopened.sort.value)
        } finally {
            originalStore.clear()
            reopenedStore.clear()
        }
    }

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
