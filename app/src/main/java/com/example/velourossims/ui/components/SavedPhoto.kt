package com.example.velourossims.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

@Composable
internal fun PiecePhoto(
    path: String?,
    loadPhoto: suspend (String) -> Bitmap?,
    modifier: Modifier = Modifier.fillMaxWidth().height(220.dp),
) {
    val image = rememberSavedPhoto(path, loadPhoto)
    if (path != null) {
        Box(modifier) {
            if (image != null) {
                Image(
                    image,
                    contentDescription = "Jewellery photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

@Composable
internal fun rememberSavedPhoto(
    path: String?,
    loadPhoto: suspend (String) -> Bitmap?,
): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, path) {
        value = null
        value = path?.let { loadPhoto(it)?.asImageBitmap() }
    }
    return image
}
