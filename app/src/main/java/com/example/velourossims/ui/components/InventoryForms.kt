package com.example.velourossims.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.velourossims.R

@Composable
internal fun InventoryForm(
    title: String,
    onBack: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(bottomBar = bottomBar) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding()
                .verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onBack != null) TextButton(onClick = onBack) { Text("Back") }
            Text(title, style = MaterialTheme.typography.headlineSmall)
            content()
        }
    }
}

@Composable
internal fun StockField(value: String, onChange: (String) -> Unit, invalid: Boolean, enabled: Boolean) {
    val count = if (value.isBlank()) 0 else value.toIntOrNull()
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            label = { Text("Stock count") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = invalid,
            supportingText = if (invalid) ({ Text("Enter a whole number of 0 or more") }) else null,
            enabled = enabled,
        )
        IconButton(
            onClick = { onChange((checkNotNull(count) - 1).toString()) },
            enabled = enabled && count != null && count > 0,
        ) { Icon(painterResource(R.drawable.ic_do_not_disturb_on), "Decrease stock") }
        IconButton(
            onClick = { onChange((checkNotNull(count) + 1).toString()) },
            enabled = enabled && count != null && count in 0 until Int.MAX_VALUE,
        ) { Icon(painterResource(R.drawable.ic_add_circle), "Increase stock") }
    }
}

@Composable
internal fun FormError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun DiscardDialog(onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text("Discard changes?") },
        confirmButton = { TextButton(onClick = onDiscard) { Text("Discard") } },
        dismissButton = { TextButton(onClick = onKeep) { Text("Keep editing") } },
    )
}
