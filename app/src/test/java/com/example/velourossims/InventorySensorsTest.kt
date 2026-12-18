package com.example.velourossims

import com.example.velourossims.ui.inventory.InventoryShakeDetector
import com.example.velourossims.ui.inventory.isLowCameraLight
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InventorySensorsTest {
    @Test
    fun shakeRequiresDeliberateMotionAndSettlingBeforeItCanRepeat() {
        val detector = InventoryShakeDetector()
        assertFalse(detector.onReading(0f, 0f, 9.81f, 0))
        assertTrue(detector.onReading(24f, 0f, 0f, 100_000_000))
        assertFalse(detector.onReading(-24f, 0f, 0f, 200_000_000))
        assertFalse(detector.onReading(0f, 0f, 9.81f, 300_000_000))
        assertFalse(detector.onReading(0f, 0f, 24f, 400_000_000))
        assertFalse(detector.onReading(0f, 0f, 9.81f, 900_000_000))
        assertTrue(detector.onReading(0f, 24f, 0f, 1_000_000_000))
    }

    @Test
    fun lowLightClearsWhenSensorBrightensOrIsUnavailable() {
        assertTrue(isLowCameraLight(3f))
        assertFalse(isLowCameraLight(500f))
        assertFalse(isLowCameraLight(null))
    }
}
