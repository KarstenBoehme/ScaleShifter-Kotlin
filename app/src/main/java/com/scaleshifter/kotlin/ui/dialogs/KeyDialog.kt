package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.runtime.Composable
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.Note

@Composable
internal fun KeyDialog(
    board: FretBoard,
    flat: Boolean,
    close: () -> Unit,
    refresh: () -> Unit
) {
    RadioListDialog(
        title = "Key",
        items = Note.entries.map { it.display(flat) },
        initialIndex = board.root.ordinal,
        close = close
    ) { index ->
        board.root = Note.entries[index]
        close()
        refresh()
    }
}
