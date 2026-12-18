package com.example.velourossims.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.velourossims.R
import com.example.velourossims.ui.components.InventoryForm

internal enum class InventoryTheme(@param:StringRes val label: Int) {
    SYSTEM(R.string.inventory_theme_system),
    LIGHT(R.string.inventory_theme_light),
    DARK(R.string.inventory_theme_dark),
}

@Composable
internal fun InventorySettings(
    theme: InventoryTheme,
    onThemeChange: (InventoryTheme) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    InventoryForm(title = stringResource(R.string.inventory_settings), bottomBar = bottomBar) {
        Text(stringResource(R.string.inventory_appearance), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            Text(stringResource(R.string.inventory_theme), style = MaterialTheme.typography.bodyMedium)
            InventoryTheme.entries.forEach { option ->
                val selected = theme == option
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            onClick = { onThemeChange(option) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Text(stringResource(option.label), modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}
