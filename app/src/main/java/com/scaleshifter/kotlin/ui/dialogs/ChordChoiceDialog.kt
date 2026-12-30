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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.ChordType
import com.scaleshifter.kotlin.models.Note

@Composable
internal fun ChordChoiceDialog(
    root: Note,
    flat: Boolean,
    close: () -> Unit,
    applyChord: (Chord) -> Unit,
    refresh: () -> Unit
) {
    var selected by remember(root) { mutableStateOf(ChordType.MAJOR) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Chord: ${root.display(flat)}") },
        text = {
            Column(
                Modifier.selectableGroup()
                    .verticalScroll(rememberScrollState())
            ) {
                ChordType.entries.forEach { type ->
                    Row(
                        Modifier.fillMaxWidth().selectable(
                            selected = selected == type,
                            role = Role.RadioButton,
                            onClick = { selected = type }
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == type, onClick = null)
                        Text(type.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                applyChord(Chord(root, selected))
                close()
                refresh()
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cancel") } }
    )
}
