package com.example.velourossims

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.velourossims.ui.inventory.InventoryPiece
import com.example.velourossims.ui.inventory.InventoryScreen
import com.example.velourossims.ui.inventory.InventorySort
import com.example.velourossims.ui.theme.VelourossIMSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val pictured = InventoryPiece(1, "Pendant", 2, 20, R.drawable.sample_lapis_lazuli)
    private val withoutPhoto = InventoryPiece(2, "Earrings", 0, 10)

    @Test
    fun placeholderKeepsPhotoSizeAndShowsZeroStock() {
        showScreen(listOf(pictured, withoutPhoto))

        compose.onNodeWithText(context.getString(R.string.inventory_stock, 0)).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.inventory_no_photo)).assertIsDisplayed()
        val image = compose.onNodeWithTag("inventory-photo-${pictured.id}", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val placeholder = compose.onNodeWithTag("inventory-photo-${withoutPhoto.id}", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        // Grid rounding can distribute one physical pixel across adjacent cells.
        assertEquals((image.right - image.left).value, (placeholder.right - placeholder.left).value, 1f)
        assertEquals((image.bottom - image.top).value, (placeholder.bottom - placeholder.top).value, 1f)
    }

    @Test
    fun longMaterialsStayOnOneEllipsizedLineAboveStock() {
        val piece = withoutPhoto.copy(materials = List(20) { "Material ${it + 1}" })
        showScreen(listOf(piece))

        val materials = compose.onNodeWithText(piece.materials.joinToString(", "), useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        materials.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            assertTrue(action(layouts))
        }
        assertEquals(1, layouts.single().lineCount)
        assertTrue(layouts.single().isLineEllipsized(0))

        val stock = compose.onNodeWithText(
            context.getString(R.string.inventory_stock, piece.stock),
            useUnmergedTree = true,
        )
        stock.assertIsDisplayed()
        assertTrue(materials.getUnclippedBoundsInRoot().bottom <= stock.getUnclippedBoundsInRoot().top)
    }

    @Test
    fun choosingOldestMovesTheOldestPieceToTheFirstSlot() {
        showScreen(listOf(pictured, withoutPhoto))

        compose.onNodeWithText(context.getString(R.string.inventory_sort)).performClick()
        compose.onNodeWithText(context.getString(R.string.inventory_oldest)).performClick()
        compose.onNodeWithText(context.getString(R.string.inventory_oldest)).assertIsDisplayed()
        val first = compose.onNodeWithTag("inventory-card-${withoutPhoto.id}").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithTag("inventory-card-${pictured.id}").getUnclippedBoundsInRoot()
        assertTrue(first.left < second.left)
    }

    @Test
    fun emptyInventoryStillLetsTheUserAddJewellery() {
        var addInvoked = false
        showScreen(emptyList(), onAdd = { addInvoked = true })

        compose.onNodeWithText(context.getString(R.string.inventory_empty)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.inventory_add)).performClick()
        compose.runOnIdle { assertTrue(addInvoked) }
    }

    private fun showScreen(pieces: List<InventoryPiece>, onAdd: () -> Unit = {}) {
        compose.setContent {
            VelourossIMSTheme {
                var sort by remember { mutableStateOf(InventorySort.NEWEST) }
                InventoryScreen(
                    pieces = sort.order(pieces),
                    sort = sort,
                    onSortChange = { sort = it },
                    onOpen = {},
                    onAdd = onAdd,
                    onMaterials = {},
                    snackbar = remember { SnackbarHostState() },
                )
            }
        }
    }
}
