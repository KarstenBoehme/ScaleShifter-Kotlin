package com.scaleshifter.kotlin.ui.fretboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.GuitarString
import com.scaleshifter.kotlin.ui.components.Pill
import com.scaleshifter.kotlin.ui.theme.TextPrimary

@Composable
internal fun StringTuningControls(
    expanded: Boolean,
    board: FretBoard,
    displayFlat: Boolean,
    controlsOnRight: Boolean,
    onToggle: () -> Unit,
    refresh: () -> Unit
) {
    Column(Modifier.width(if (expanded) 144.dp else 48.dp).fillMaxHeight()) {
        Row(
            Modifier.weight(0.67f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (expanded) {
                Pill(
                    "−",
                    Modifier.width(48.dp)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    GuitarString.entries.forEach { board.tune(it, -1) }
                    refresh()
                }
            }
            Pill(
                if (expanded != controlsOnRight) "‹" else "›",
                Modifier.width(48.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                if (expanded) "Collapse tuning controls" else "Expand tuning controls",
                onClick = onToggle
            )
            if (expanded) {
                Pill(
                    "+",
                    Modifier.width(48.dp)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    GuitarString.entries.forEach { board.tune(it, 1) }
                    refresh()
                }
            }
        }
        GuitarString.entries.forEach { string ->
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (expanded) {
                    Pill(
                        "−",
                        Modifier.width(48.dp)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp),
                        "Tune ${string.name} down"
                    ) {
                        board.tune(string, -1)
                        refresh()
                    }
                }
                Text(
                    board.tuning.notes[string.ordinal].display(displayFlat),
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(48.dp)
                )
                if (expanded) {
                    Pill(
                        "+",
                        Modifier.width(48.dp)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp),
                        "Tune ${string.name} up"
                    ) {
                        board.tune(string, 1)
                        refresh()
                    }
                }
            }
        }
    }
}
