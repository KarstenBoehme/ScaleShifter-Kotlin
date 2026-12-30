package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.Tuning
import com.scaleshifter.kotlin.persistence.Catalog

@Composable
internal fun ConfirmDeleteTuningDialog(
    catalog: Catalog,
    board: FretBoard,
    tuning: Tuning,
    close: () -> Unit,
    refresh: () -> Unit
) {
    AlertDialog(
        onDismissRequest = close,
        text = { Text("Delete ${tuning.description}?") },
        confirmButton = {
            TextButton(onClick = {
                catalog.deleteTuning(tuning)
                if (board.tuning.id == tuning.id) {
                    board.tuning = catalog.tunings().first { it.id == 1L }
                }
                close()
                refresh()
            }) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cancel") } }
    )
}
