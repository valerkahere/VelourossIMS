package com.example.velourossims

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.velourossims.data.room.InventoryDatabase
import com.example.velourossims.data.room.InventoryRepository
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun renamingSharedMaterialUpdatesBothActiveDetailsFlows() = runBlocking {
        withDatabase(inMemoryDatabase()) { database ->
            val repository = InventoryRepository(database)
            val original = "Pearl"
            val renamed = "Freshwater pearl"
            val material = checkNotNull(repository.addMaterial(original))
            val first = repository.saveJewellery(null, "Bracelet", 2, setOf(material), null)
            val second = repository.saveJewellery(null, "Necklace", 0, setOf(material), null)
            withTimeout(10_000) {
                val initialReads = Channel<Unit>(capacity = 2)
                val observers = listOf(first, second).map { id ->
                    async {
                        repository.observeJewellery(id)
                            .onEach { if (it?.materials?.single()?.name == original) initialReads.trySend(Unit) }
                            .first { it?.materials?.single()?.name == renamed }
                    }
                }
                repeat(observers.size) { initialReads.receive() }
                assertTrue(repository.renameMaterial(material, renamed))
                assertEquals(
                    setOf(first, second),
                    observers.map { checkNotNull(it.await()).jewellery.id }.toSet(),
                )
            }
        }
    }

    @Test
    fun editsAndDeletionPersistWithoutRemovingSharedMaterial() = runBlocking {
        val name = "inventory-test-${UUID.randomUUID()}.db"
        try {
            var deletedId = 0L
            var retainedId = 0L
            var materialId = 0L
            withDatabase(Room.databaseBuilder(context, InventoryDatabase::class.java, name).build()) { database ->
                val repository = InventoryRepository(database)
                materialId = checkNotNull(repository.addMaterial("Quartz"))
                deletedId = repository.saveJewellery(null, "Ring", 2, setOf(materialId), null)
                retainedId = repository.saveJewellery(null, "Pendant", 0, setOf(materialId), null)
                val before = checkNotNull(repository.observeJewellery(retainedId).first()).jewellery
                assertEquals(
                    retainedId,
                    repository.saveJewellery(retainedId, "Small pendant", 0, setOf(materialId), null),
                )
                assertTrue(repository.updateStock(retainedId, 1))
                assertEquals(before.createdAt, repository.observeJewellery(retainedId).first()?.jewellery?.createdAt)
                assertTrue(repository.deleteJewellery(deletedId))
            }
            withDatabase(Room.databaseBuilder(context, InventoryDatabase::class.java, name).build()) { database ->
                val repository = InventoryRepository(database)
                assertNull(repository.observeJewellery(deletedId).first())
                val survivor = checkNotNull(repository.observeJewellery(retainedId).first())
                assertEquals("Small pendant", survivor.jewellery.name)
                assertEquals(1, survivor.jewellery.stock)
                assertEquals(materialId, survivor.materials.single().id)
                assertEquals(materialId, repository.observeMaterials().first().single().id)
                assertEquals(retainedId, repository.observeInventory().first().single().id)
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test
    fun invalidLinkRollsBackEditsAndDuplicateNamesAreRejected() = runBlocking {
        withDatabase(inMemoryDatabase()) { database ->
            val repository = InventoryRepository(database)
            val pearl = checkNotNull(repository.addMaterial("Pearl"))
            val stone = checkNotNull(repository.addMaterial("Quartz"))
            assertNull(repository.addMaterial(" pearl "))
            assertFalse(repository.renameMaterial(stone, "PEARL"))
            val id = repository.saveJewellery(null, "Ring", 2, setOf(pearl), null)
            val before = checkNotNull(repository.observeJewellery(id).first())
            val result = runCatching {
                repository.saveJewellery(id, "Changed", 3, setOf(Long.MAX_VALUE), null)
            }
            assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
            assertEquals(before, repository.observeJewellery(id).first())
        }
    }

    private fun inMemoryDatabase() =
        Room.inMemoryDatabaseBuilder(context, InventoryDatabase::class.java).build()

    private suspend fun withDatabase(
        database: InventoryDatabase,
        test: suspend (InventoryDatabase) -> Unit,
    ) {
        try {
            test(database)
        } finally {
            database.close()
        }
    }
}
