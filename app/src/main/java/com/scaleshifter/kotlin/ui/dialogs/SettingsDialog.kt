package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.ui.components.Pill
import com.scaleshifter.kotlin.ui.theme.Mint
import com.scaleshifter.kotlin.ui.theme.TextPrimary

@Composable
internal fun SettingsDialog(
    board: FretBoard,
    displayMode: String,
    notation: String,
    leftHanded: Boolean,
    close: () -> Unit,
    openChoice: (Int) -> Unit,
    toggleLeftHanded: () -> Unit,
    refresh: () -> Unit
) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Settings") },
        text = {
            Column {
                listOf(
                    "Note display: ${settingLabel(displayMode)}",
                    "Notation: ${settingLabel(notation)}",
                    "Left-handed: ${if (leftHanded) "Yes" else "No"}"
                ).forEachIndexed { index, item ->
                    Text(
                        item,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth()
                            .clickable {
                                if (index < 2) openChoice(index)
                                else toggleLeftHanded()
                            }
                            .padding(vertical = 12.dp)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Capo", color = TextPrimary, fontSize = 16.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill(
                            "−",
                            description = "Decrease capo",
                            modifier = Modifier.width(48.dp).height(32.dp)
                        ) {
                            board.capo = (board.capo - 1).coerceAtLeast(0)
                            refresh()
                        }
                        Text(
                            "${board.capo}",
                            color = Mint,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(28.dp).semantics {
                                contentDescription = "Capo ${board.capo}"
                            }
                        )
                        Pill(
                            "+",
                            modifier = Modifier.width(48.dp).height(32.dp),
                            description = "Increase capo"
                        ) {
                            board.capo = (board.capo + 1).coerceAtMost(23)
                            refresh()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } }
    )
}
