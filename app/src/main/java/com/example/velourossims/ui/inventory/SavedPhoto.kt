package com.example.velourossims.ui.inventory

import android.graphics.ImageDecoder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberSavedPhoto(path: String?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, path) {
        value = null
        value = path?.let {
            withContext(Dispatchers.IO) {
                try {
                    val source = ImageDecoder.createSource(File(it))
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val longestSide = maxOf(info.size.width, info.size.height)
                        var sample = 1
                        while (longestSide / sample > 1200) sample *= 2
                        decoder.setTargetSampleSize(sample)
                    }.asImageBitmap()
                } catch (_: IOException) {
                    null
                }
            }
        }
    }
    return image
}
