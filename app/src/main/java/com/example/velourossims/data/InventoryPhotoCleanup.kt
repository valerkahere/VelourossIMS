package com.example.velourossims.data

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PHOTO_PATH = "photoPath"

internal fun inventoryPhotoDirectory(context: Context) = File(context.filesDir, "inventory-photos")

internal fun enqueuePhotoCleanup(context: Context, path: String) {
    try {
        val request = OneTimeWorkRequestBuilder<InventoryPhotoCleanupWorker>()
            .setInputData(workDataOf(PHOTO_PATH to path))
            .build()
        WorkManager.getInstance(context).enqueue(request)
    } catch (failure: IllegalStateException) {
        Log.e("InventoryPhotoCleanup", "Could not enqueue cleanup for the saved photo", failure)
    }
}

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

internal suspend fun removeObsoletePhoto(context: Context, database: InventoryDatabase, path: String): Boolean {
    val file = File(path).canonicalFile
    val isCapturedOrPicked = file.parentFile == inventoryPhotoDirectory(context).canonicalFile &&
        ((file.name.startsWith("capture-") && file.extension == "jpg") ||
            (file.name.startsWith("gallery-") && file.extension == "image"))
    val isImportedDemo = file.parentFile == context.filesDir.canonicalFile &&
        file.name.startsWith("demo-") && file.extension == "jpg"
    if (!isCapturedOrPicked && !isImportedDemo) return true
    return database.withTransaction {
        val dao = database.inventoryDao()
        if (dao.hasPhotoReference(path) || (path != file.path && dao.hasPhotoReference(file.path))) {
            true
        } else {
            file.delete() || !file.exists()
        }
    }
}
