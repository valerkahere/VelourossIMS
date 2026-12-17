package com.example.velourossims

import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.velourossims.ui.inventory.InventorySample
import com.example.velourossims.ui.theme.VelourossIMSTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isDebugBuild = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val showEmptyInventory = isDebugBuild && intent.getBooleanExtra("empty_inventory", false)
        setContent {
            VelourossIMSTheme {
                InventorySample(showEmptyInventory)
            }
        }
    }
}
