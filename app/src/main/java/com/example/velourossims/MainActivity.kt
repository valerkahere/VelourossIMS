package com.example.velourossims

import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.velourossims.ui.inventory.InventoryApp
import com.example.velourossims.ui.inventory.InventorySample
import com.example.velourossims.ui.inventory.InventoryTheme
import com.example.velourossims.ui.inventory.InventoryViewModel
import com.example.velourossims.ui.theme.VelourossIMSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val debug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val emptySample = debug && intent.getBooleanExtra("empty_inventory", false)
        val sample = debug && intent.getBooleanExtra("inventory_sample", false)
        setContent {
            if (sample || emptySample) {
                VelourossIMSTheme { InventorySample(emptySample) }
            } else {
                val model: InventoryViewModel = viewModel()
                val theme by model.theme.collectAsStateWithLifecycle()
                val darkTheme = when (theme) {
                    InventoryTheme.SYSTEM -> isSystemInDarkTheme()
                    InventoryTheme.LIGHT -> false
                    InventoryTheme.DARK -> true
                }
                VelourossIMSTheme(darkTheme = darkTheme) { InventoryApp(model) }
            }
        }
    }
}
