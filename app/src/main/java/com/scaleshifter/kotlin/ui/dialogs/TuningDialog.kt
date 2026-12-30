package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.persistence.Catalog

@Composable
internal fun TuningDialog(
    catalog: Catalog,
    board: FretBoard,
    flat: Boolean,
    version: Int,
    close: () -> Unit,
    openSave: () -> Unit,
    openDelete: () -> Unit,
    refresh: () -> Unit
) {
    val tunings = remember(version) { catalog.tunings() }
    RadioListDialog(
        title = "Select tuning",
        items = tunings.map { "${it.display(flat)}  ${it.description}" },
        initialIndex = tunings.indexOf(board.tuning).coerceAtLeast(0),
        close = close,
        neutral = {
            TextButton(onClick = openSave) { Text("Save") }
            TextButton(onClick = openDelete) { Text("Delete") }
        }
    ) { index ->
        board.tuning = tunings[index]
        close()
        refresh()
    }
}
