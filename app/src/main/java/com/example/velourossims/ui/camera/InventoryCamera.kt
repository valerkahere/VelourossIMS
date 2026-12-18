package com.example.velourossims.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.Sensor
import android.util.Log
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.velourossims.ui.components.PiecePhoto
import com.example.velourossims.ui.sensors.ObserveInventorySensor
import com.example.velourossims.ui.sensors.isLowCameraLight
import java.io.File
import java.io.IOException

@Composable
internal fun InventoryCamera(
    onCancel: () -> Unit,
    onAccept: (String) -> Unit,
    createPhoto: () -> File,
    discardPhoto: (String) -> Unit,
    loadPhoto: suspend (String) -> Bitmap?,
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var requested by rememberSaveable { mutableStateOf(false) }
    var reviewPath by rememberSaveable { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }
    LaunchedEffect(granted, requested) {
        if (!granted && !requested) {
            requested = true
            permission.launch(Manifest.permission.CAMERA)
        }
    }

    val cancel = {
        reviewPath?.let(discardPhoto)
        reviewPath = null
        onCancel()
    }
    BackHandler(onBack = cancel)
    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Camera", style = MaterialTheme.typography.headlineSmall)
            val path = reviewPath
            when {
                path != null -> {
                    PiecePhoto(path, loadPhoto, Modifier.weight(1f).fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            discardPhoto(path)
                            reviewPath = null
                        }) { Text("Retake") }
                        Button(onClick = {
                            reviewPath = null
                            onAccept(path)
                        }) { Text("Use photo") }
                        TextButton(onClick = cancel) { Text("Cancel") }
                    }
                }
                granted -> CameraPreview(
                    onCapture = { reviewPath = it },
                    onCancel = cancel,
                    createPhoto = createPhoto,
                    discardPhoto = discardPhoto,
                )
                else -> {
                    Text("Camera permission is needed to take a photo in the app.")
                    TextButton(onClick = cancel) { Text("Cancel") }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.CameraPreview(
    onCapture: (String) -> Unit,
    onCancel: () -> Unit,
    createPhoto: () -> File,
    discardPhoto: (String) -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val view = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            clipChildren = true
            clipToPadding = true
        }
    }
    var attempt by remember { mutableStateOf(0) }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var pending by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var active by remember { mutableStateOf(false) }
    var lux by remember { mutableStateOf<Float?>(null) }
    ObserveInventorySensor(Sensor.TYPE_LIGHT) { lux = it.values[0] }

    DisposableEffect(view, owner, attempt) {
        active = true
        var disposed = false
        var provider: ProcessCameraProvider? = null
        val preview = Preview.Builder().build()
        val imageCapture = ImageCapture.Builder().build()
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!disposed) {
                try {
                    provider = future.get().also {
                        preview.setSurfaceProvider(view.surfaceProvider)
                        it.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                    }
                    capture = imageCapture
                } catch (failure: Exception) {
                    Log.w("InventoryCamera", "Could not start camera", failure)
                    problem = "Could not start the camera. Try again."
                }
            }
        }, executor)
        onDispose {
            active = false
            disposed = true
            provider?.unbind(preview, imageCapture)
            capture = null
        }
    }

    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
    }
    if (isLowCameraLight(lux)) Text("Low light. Add more light for a clearer photo.")
    problem?.let { Text(it) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            enabled = !pending && (capture != null || problem != null),
            onClick = {
                val camera = capture
                problem = null
                if (camera == null) {
                    attempt += 1
                } else {
                    val file = try {
                        createPhoto()
                    } catch (failure: IOException) {
                        Log.w("InventoryCamera", "Could not create photo file", failure)
                        problem = "Could not save the photo. Try again."
                        return@Button
                    }
                    pending = true
                    camera.targetRotation = view.display?.rotation ?: Surface.ROTATION_0
                    camera.takePicture(
                        ImageCapture.OutputFileOptions.Builder(file).build(),
                        executor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                if (active) {
                                    pending = false
                                    onCapture(file.absolutePath)
                                } else {
                                    discardPhoto(file.absolutePath)
                                }
                            }

                            override fun onError(error: ImageCaptureException) {
                                discardPhoto(file.absolutePath)
                                if (active) {
                                    pending = false
                                    problem = "Could not take the photo. Try again."
                                }
                            }
                        },
                    )
                }
            },
        ) { Text(if (capture == null && problem != null) "Try again" else "Take photo") }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}
