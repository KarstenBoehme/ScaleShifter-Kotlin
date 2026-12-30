package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun RadioListDialog(
    title: String,
    items: List<String>,
    initialIndex: Int,
    close: () -> Unit,
    neutral: (@Composable () -> Unit)? = null,
    onApply: (Int) -> Unit
) {
    var selected by remember(initialIndex) { mutableIntStateOf(initialIndex) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title) },
        text = {
            Column(
                Modifier.selectableGroup().verticalScroll(rememberScrollState())
            ) {
                items.forEachIndexed { index, item ->
                    Row(
                        Modifier.fillMaxWidth().selectable(
                            selected = selected == index,
                            role = Role.RadioButton,
                            onClick = { selected = index }
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == index, onClick = null)
                        Text(item)
                    }
                }
            }
        },
        confirmButton = {
            Row {
                neutral?.invoke()
                TextButton(onClick = { onApply(selected) }) { Text("Apply") }
            }
        },
        dismissButton = {
            TextButton(onClick = close) { Text("Cancel") }
        }
    )
}
