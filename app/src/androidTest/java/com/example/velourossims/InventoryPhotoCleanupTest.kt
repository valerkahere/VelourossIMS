package com.example.velourossims

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.velourossims.data.InventoryPhotoCleanupWorker
import com.example.velourossims.data.photos.inventoryPhotoDirectory
import com.example.velourossims.data.photos.removeObsoletePhoto
import com.example.velourossims.data.room.InventoryDatabase
import com.example.velourossims.data.room.InventoryRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryPhotoCleanupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun cleanupKeepsReferencedAndForeignFilesAndToleratesAnAbsentFile() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, InventoryDatabase::class.java).build()
        val photo = newPhoto()
        val unrelated = File.createTempFile("unrelated-", ".jpg", context.cacheDir)
        try {
            val repository = InventoryRepository(database)
            val pearl = checkNotNull(repository.addMaterial("Pearl"))
            val id = repository.saveJewellery(null, "Ring", 1, setOf(pearl), photo.path)

            assertTrue(removeObsoletePhoto(context, database, photo.path))
            assertTrue(photo.exists())
            assertTrue(removeObsoletePhoto(context, database, unrelated.path))
            assertTrue(unrelated.exists())

            repository.deleteJewellery(id)
            assertTrue(removeObsoletePhoto(context, database, photo.path))
            assertFalse(photo.exists())
            assertTrue(removeObsoletePhoto(context, database, photo.path))
        } finally {
            photo.delete()
            unrelated.delete()
            database.close()
        }
        Unit
    }

    @Test
    fun workManagerRunsCleanupForAnUnreferencedPhoto() = runBlocking {
        val photo = newPhoto()
        val request = OneTimeWorkRequestBuilder<InventoryPhotoCleanupWorker>()
            .setInputData(workDataOf("photoPath" to photo.path))
            .build()
        val workManager = WorkManager.getInstance(context)
        try {
            workManager.enqueue(request)
            val result = withTimeout(20_000) {
                workManager.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true }
            }
            assertEquals(WorkInfo.State.SUCCEEDED, result?.state)
            assertFalse(photo.exists())
        } finally {
            workManager.cancelWorkById(request.id)
            photo.delete()
        }
        Unit
    }

    private fun newPhoto(): File {
        val directory = inventoryPhotoDirectory(context)
        directory.mkdirs()
        return File.createTempFile("capture-", ".jpg", directory)
    }
}
