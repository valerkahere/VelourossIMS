package com.example.velourossims.ui.inventory

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.sqrt

internal class InventoryShakeDetector {
    private var armed = true
    private var lastShake: Long? = null

    fun onReading(x: Float, y: Float, z: Float, timestampNanos: Long): Boolean {
        val acceleration = sqrt(x * x + y * y + z * z)
        if (acceleration < 14f) armed = true
        if (!armed || acceleration < 22f) return false
        armed = false
        if (lastShake?.let { timestampNanos - it < 750_000_000L } == true) return false
        lastShake = timestampNanos
        return true
    }
}

internal fun isLowCameraLight(lux: Float?) = lux != null && lux >= 0f && lux < 20f

@Composable
internal fun ObserveInventorySensor(type: Int, onReading: (SensorEvent) -> Unit) {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(SensorManager::class.java) }
    val currentCallback by rememberUpdatedState(onReading)
    LifecycleResumeEffect(type, manager) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) = currentCallback(event)
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager?.getDefaultSensor(type)?.let { sensor ->
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onPauseOrDispose { manager?.unregisterListener(listener) }
    }
}
