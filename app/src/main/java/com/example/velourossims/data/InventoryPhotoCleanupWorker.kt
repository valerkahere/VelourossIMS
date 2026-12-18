package com.example.velourossims.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.velourossims.data.photos.PHOTO_PATH
import com.example.velourossims.data.photos.removeObsoletePhoto
import com.example.velourossims.data.room.InventoryDatabase
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// WorkManager persists this class name for already queued cleanups.
class InventoryPhotoCleanupWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val path = inputData.getString(PHOTO_PATH) ?: return@withContext Result.failure()
        val database = InventoryDatabase.open(applicationContext)
        try {
            if (removeObsoletePhoto(applicationContext, database, path)) Result.success()
            else Result.retry()
        } catch (_: IOException) {
            Result.retry()
        } finally {
            database.close()
        }
    }
}
