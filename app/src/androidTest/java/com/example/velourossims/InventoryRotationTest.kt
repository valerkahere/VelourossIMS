package com.example.velourossims

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InventoryRotationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun rotatingKeepsTheUnsavedJewelleryDraftOpen() {
        val draftName = "Unsaved bracelet"
        val scenario = compose.activityRule.scenario
        val initial = compose.activity.resources.configuration.orientation
        val target = if (initial == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        compose.onNodeWithText("Add Jewellery").performClick()
        compose.onNodeWithText("Name").performScrollTo().performTextInput(draftName)
        try {
            scenario.onActivity { it.requestedOrientation = target }
            compose.waitUntil(10_000) {
                compose.activity.resources.configuration.orientation != initial
            }
            compose.onNodeWithText(draftName).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Save").performScrollTo().assertIsDisplayed()
        } finally {
            scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
    }
}
