package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.persistence.Catalog

@Composable
internal fun ScaleDialog(
    catalog: Catalog,
    board: FretBoard,
    close: () -> Unit,
    refresh: () -> Unit
) {
    val scales = remember { catalog.scales() }
    RadioListDialog(
        title = "Scale",
        items = scales.map { it.name },
        initialIndex = scales.indexOf(board.scale).coerceAtLeast(0),
        close = close
    ) { index ->
        board.scale = scales[index]
        close()
        refresh()
    }
}
