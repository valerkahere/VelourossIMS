package com.example.velourossims

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.velourossims.ui.inventory.InventorySample
import com.example.velourossims.ui.theme.VelourossIMSTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryEvidenceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun inventorySampleRendersInBothThemesAndOrientations() {
        val scenario = compose.activityRule.scenario
        val dark = mutableStateOf(false)
        val orientations = mapOf(
            "portrait" to ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            "landscape" to ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
        )
        try {
            for ((orientation, requestedOrientation) in orientations) {
                scenario.onActivity { it.requestedOrientation = requestedOrientation }
                val expected = if (orientation == "portrait") Configuration.ORIENTATION_PORTRAIT
                else Configuration.ORIENTATION_LANDSCAPE
                compose.waitUntil(10_000) {
                    compose.activity.resources.configuration.orientation == expected
                }
                scenario.onActivity { activity ->
                    activity.setContent {
                        VelourossIMSTheme(darkTheme = dark.value) { InventorySample(false) }
                    }
                }
                for (theme in listOf("light", "dark")) {
                    compose.runOnIdle { dark.value = theme == "dark" }
                    compose.onNodeWithText(compose.activity.getString(R.string.inventory_add)).assertExists()
                    scenario.onActivity { activity ->
                        val root = activity.findViewById<android.view.View>(android.R.id.content)
                        val screenshot = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                        Canvas(screenshot).drawColor(Color.WHITE)
                        root.draw(Canvas(screenshot))
                        val destination = File(activity.cacheDir, "inventory-2-3-$theme-$orientation.png")
                        destination.outputStream().use { output ->
                            check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, output))
                        }
                    }
                }
            }
        } finally {
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }
}
