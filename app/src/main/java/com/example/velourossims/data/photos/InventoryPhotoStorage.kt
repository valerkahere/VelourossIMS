package com.example.velourossims.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class InventoryPhotoStorage(
    private val context: Context,
    private val scheduleCleanup: (String) -> Unit = { enqueuePhotoCleanup(context, it) },
) {
    fun createCaptureFile(): File = createPhotoFile("capture-", ".jpg")

    suspend fun importGalleryPhoto(uri: Uri): String {
        var stagedFile: File? = null
        try {
            return withContext(Dispatchers.IO) {
                val file = createPhotoFile("gallery-", ".image")
                stagedFile = file
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("The selected photo could not be opened")
                input.use { source -> file.outputStream().use { source.copyTo(it) } }
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
                    decoder.setTargetSize(1, 1)
                }.recycle()
                file.absolutePath
            }
        } catch (failure: Exception) {
            stagedFile?.delete()
            throw failure
        }
    }

    fun discardPhoto(path: String) {
        File(path).delete()
    }

    fun cleanUpSavedPhoto(path: String) {
        scheduleCleanup(path)
    }

    suspend fun loadPhoto(path: String): Bitmap? = loadInventoryPhoto(path)

    private fun createPhotoFile(prefix: String, suffix: String): File {
        val directory = inventoryPhotoDirectory(context)
        directory.mkdirs()
        return File.createTempFile(prefix, suffix, directory)
    }
}

internal suspend fun loadInventoryPhoto(path: String): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val source = ImageDecoder.createSource(File(path))
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longestSide = maxOf(info.size.width, info.size.height)
            var sample = 1
            while (longestSide / sample > 1200) sample *= 2
            decoder.setTargetSampleSize(sample)
        }
    } catch (_: IOException) {
        null
    }
}
