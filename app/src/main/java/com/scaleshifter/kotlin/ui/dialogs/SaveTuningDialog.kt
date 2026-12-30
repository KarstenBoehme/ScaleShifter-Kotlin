package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.persistence.Catalog

@Composable
internal fun SaveTuningDialog(
    catalog: Catalog,
    board: FretBoard,
    close: () -> Unit,
    refresh: () -> Unit
) {
    var description by remember {
        mutableStateOf(board.tuning.display(flat = false))
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Save tuning") },
        text = {
            OutlinedTextField(
                description,
                { description = it },
                placeholder = { Text("Description") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val text = description.trim()
                val id = catalog.addTuning(board.tuning, text)
                board.tuning = board.tuning.copy(
                    id = id,
                    description = text,
                    locked = false
                )
                close()
                refresh()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = close) { Text("Cancel") }
        }
    )
}
